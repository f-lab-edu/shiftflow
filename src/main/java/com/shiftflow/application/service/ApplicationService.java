package com.shiftflow.application.service;

import java.time.DayOfWeek;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.shiftflow.application.dto.ApplicationCreateRequest;
import com.shiftflow.application.dto.ApplicationResponse;
import com.shiftflow.application.entity.Application;
import com.shiftflow.application.entity.ApplicationStatus;
import com.shiftflow.application.repository.ApplicationRepository;
import com.shiftflow.global.exception.ResourceNotFoundException;
import com.shiftflow.penalty.entity.Penalty;
import com.shiftflow.penalty.entity.PenaltyType;
import com.shiftflow.penalty.repository.PenaltyRepository;
import com.shiftflow.shift.entity.Shift;
import com.shiftflow.shift.entity.ShiftStatus;
import com.shiftflow.shift.service.ShiftService;
import com.shiftflow.user.entity.User;
import com.shiftflow.user.service.UserService;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class ApplicationService {

    private static final int WEEKLY_APPLICATION_LIMIT = 6;
    private static final int CONSECUTIVE_DAYS_LIMIT = 10;
    private static final int REST_HOURS_LIMIT = 11;

    private final ApplicationRepository applicationRepository;
    private final PenaltyRepository penaltyRepository;
    private final UserService userService;
    private final ShiftService shiftService;

    // All or Nothing: 하나라도 검증에 실패하면 전체를 롤백한다.
    @Transactional
    public List<ApplicationResponse> apply(Long userId, ApplicationCreateRequest request) {
        User user = userService.getUserEntity(userId);

        List<Shift> shifts = new ArrayList<>();
        Set<Long> requestedShiftIds = new HashSet<>();
        // BR-07: 아직 저장되지 않은 이번 배치 내 신청 건을 주(週) 시작일 기준으로 임시 집계
        Map<LocalDate, Long> weekStartCounts = new HashMap<>();
        // BR-08: 이번 배치에서 이미 검증을 통과한 근무일들을 누적 저장
        Set<LocalDate> confirmedDatesInBatch = new HashSet<>();
        // BR-09: 이번 배치에서 이미 검증을 통과한 Shift들을 누적 저장
        List<Shift> confirmedShiftsInBatch = new ArrayList<>();

        for (Long shiftId : request.shiftIds()) {
            Shift shift = shiftService.getShiftEntity(shiftId);

            if (!requestedShiftIds.add(shiftId)) {
                throw new IllegalStateException(formatShiftDate(shift) + " 근무가 신청 목록에 중복 포함되어 있습니다.");
            }

            validateApplication(user, shift, weekStartCounts);
            validateConsecutiveDays(user, shift.getShiftDate(), confirmedDatesInBatch);
            validateRestTime(user, shift, confirmedShiftsInBatch);
            shifts.add(shift);
        }

        List<Application> applications = shifts.stream()
                .map(shift -> Application.builder().user(user).shift(shift).build())
                .toList();

        return applicationRepository.saveAll(applications).stream()
                .map(ApplicationResponse::from)
                .toList();
    }

    private void validateApplication(User user, Shift shift, Map<LocalDate, Long> weekStartCounts) {
        // 모집상태검사
        if (shift.getStatus() != ShiftStatus.OPEN) {
            throw new IllegalStateException(formatShiftDate(shift) + " 근무는 이미 마감되었습니다.");
        }

        // 중복검사
        boolean alreadyApplied = applicationRepository.existsByUserIdAndShiftIdAndStatusIn(
                user.getId(), shift.getId(), List.of(ApplicationStatus.PENDING, ApplicationStatus.APPROVED));

        if (alreadyApplied) {
            throw new IllegalStateException(formatShiftDate(shift) + " 근무는 이미 신청하셨습니다.");
        }

        // 재신청 제한 검사 (BR-06)
        boolean hasCancelHistory = penaltyRepository
                .existsByUserIdAndShift_WorkplaceIdAndShift_ShiftDateAndShift_ShiftTypeAndTypeIn(
                        user.getId(), shift.getWorkplace().getId(), shift.getShiftDate(), shift.getShiftType(),
                        List.of(PenaltyType.CANCEL_BEFORE_CONFIRM, PenaltyType.CANCEL_AFTER_CONFIRM));

        if (hasCancelHistory) {
            throw new IllegalStateException(formatShiftDate(shift) + " 근무는 취소 이력이 있어 동일 조건으로 재신청할 수 없습니다.");
        }

        // 주 6일 제한 검사 (BR-07): 일요일 시작 ~ 토요일 끝
        LocalDate weekStart = shift.getShiftDate().with(TemporalAdjusters.previousOrSame(DayOfWeek.SUNDAY));
        LocalDate weekEnd = shift.getShiftDate().with(TemporalAdjusters.nextOrSame(DayOfWeek.SATURDAY));

        long savedCount = applicationRepository.countByUserIdAndShift_ShiftDateBetweenAndStatusIn(
                user.getId(), weekStart, weekEnd, List.of(ApplicationStatus.PENDING, ApplicationStatus.APPROVED));
        long pendingInBatchCount = weekStartCounts.getOrDefault(weekStart, 0L);

        if (savedCount + pendingInBatchCount >= WEEKLY_APPLICATION_LIMIT) {
            throw new IllegalStateException(formatShiftDate(shift) + " 근무는 주 6일을 초과하여 신청할 수 없습니다.");
        }

        weekStartCounts.merge(weekStart, 1L, Long::sum);
    }

    // 연속 10일 제한 검사 (BR-08): targetDate로부터 최근 14일 내 신청 이력 + 이번 배치 내 이력을 합쳐
    // targetDate를 마지막 날로 했을 때의 연속 근무일수를 계산한다.
    private void validateConsecutiveDays(User user, LocalDate targetDate, Set<LocalDate> confirmedDatesInBatch) {
        List<LocalDate> dbDates = applicationRepository.findShiftDateByUserIdAndShift_ShiftDateBetweenAndStatusIn(
                user.getId(), targetDate.minusDays(13), targetDate,
                List.of(ApplicationStatus.PENDING, ApplicationStatus.APPROVED));

        TreeSet<LocalDate> confirmedDates = new TreeSet<>(dbDates);
        confirmedDates.addAll(confirmedDatesInBatch);
        confirmedDates.add(targetDate);

        int consecutiveDays = 0;
        LocalDate cursor = targetDate;
        while (confirmedDates.contains(cursor)) {
            consecutiveDays++;
            cursor = cursor.minusDays(1);
        }

        if (consecutiveDays > CONSECUTIVE_DAYS_LIMIT) {
            throw new IllegalStateException(formatDate(targetDate) + " 근무는 연속 10일을 초과하여 신청할 수 없습니다.");
        }

        confirmedDatesInBatch.add(targetDate);
    }

    // 11시간 휴식 제한 검사 (BR-09): 신청하려는 근무의 전후 근접 근무들과 겹치거나
    // 사이 간격이 11시간 미만이면 위반으로 판단한다.
    private void validateRestTime(User user, Shift newShift, List<Shift> confirmedShiftsInBatch) {
        TimeRange newRange = calculateActualStartEnd(newShift);

        List<Shift> dbShifts = applicationRepository.findShiftsByUserIdAndShift_ShiftDateBetweenAndStatusIn(
                user.getId(), newShift.getShiftDate().minusDays(1), newShift.getShiftDate().plusDays(1),
                List.of(ApplicationStatus.PENDING, ApplicationStatus.APPROVED));

        List<Shift> candidateShifts = new ArrayList<>(dbShifts);
        candidateShifts.addAll(confirmedShiftsInBatch);

        for (Shift existingShift : candidateShifts) {
            TimeRange existingRange = calculateActualStartEnd(existingShift);

            boolean overlaps = newRange.start().isBefore(existingRange.end())
                    && existingRange.start().isBefore(newRange.end());

            Duration gapAfterExisting = Duration.between(existingRange.end(), newRange.start());
            Duration gapAfterNew = Duration.between(newRange.end(), existingRange.start());

            boolean insufficientRest =
                    (!gapAfterExisting.isNegative() && gapAfterExisting.toHours() < REST_HOURS_LIMIT)
                            || (!gapAfterNew.isNegative() && gapAfterNew.toHours() < REST_HOURS_LIMIT);

            if (overlaps || insufficientRest) {
                throw new IllegalStateException(
                        formatShiftDate(newShift) + " 근무는 기존 근무와 11시간 이내이거나 시간이 겹쳐 신청할 수 없습니다.");
            }
        }

        confirmedShiftsInBatch.add(newShift);
    }

    // 자정을 넘는 근무(예: 22:00~06:00)의 실제 시작/종료 시각을 계산한다.
    private static TimeRange calculateActualStartEnd(Shift shift) {
        LocalDateTime start = LocalDateTime.of(shift.getShiftDate(), shift.getStartTime());
        LocalDate endDate = shift.getEndTime().isBefore(shift.getStartTime())
                ? shift.getShiftDate().plusDays(1)
                : shift.getShiftDate();
        LocalDateTime end = LocalDateTime.of(endDate, shift.getEndTime());

        return new TimeRange(start, end);
    }

    private record TimeRange(LocalDateTime start, LocalDateTime end) {
    }

    private static String formatShiftDate(Shift shift) {
        return formatDate(shift.getShiftDate());
    }

    private static String formatDate(LocalDate date) {
        return date.format(DateTimeFormatter.ofPattern("M월 d일", Locale.KOREA));
    }

    // FSD-3.2.1
    @Transactional
    public void cancel(Long userId, Long applicationId) {
        Application application = applicationRepository.findById(applicationId)
                .orElseThrow(() -> new ResourceNotFoundException("존재하지 않는 신청입니다."));

        if (!application.getUser().getId().equals(userId)) {
            throw new IllegalStateException("본인의 신청만 취소할 수 있습니다.");
        }

        ApplicationStatus previousStatus = application.getStatus();
        if (previousStatus != ApplicationStatus.PENDING && previousStatus != ApplicationStatus.APPROVED) {
            throw new IllegalStateException("취소할 수 없는 상태입니다.");
        }

        application.cancel();

        Penalty penalty = previousStatus == ApplicationStatus.PENDING
                ? Penalty.forCancelBeforeConfirm(application.getUser(), application.getShift())
                : Penalty.forCancelAfterConfirm(application.getUser(), application.getShift());
        penaltyRepository.save(penalty);
    }

    // FSD-3.3.1
    @Transactional(readOnly = true)
    public List<ApplicationResponse> getMyApplications(Long userId) {
        return applicationRepository.findAllByUserId(userId).stream()
                .map(ApplicationResponse::from)
                .toList();
    }
}
