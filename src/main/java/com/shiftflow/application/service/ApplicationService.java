package com.shiftflow.application.service;

import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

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

        for (Long shiftId : request.shiftIds()) {
            Shift shift = shiftService.getShiftEntity(shiftId);

            if (!requestedShiftIds.add(shiftId)) {
                throw new IllegalStateException(formatShiftDate(shift) + " 근무가 신청 목록에 중복 포함되어 있습니다.");
            }

            validateApplication(user, shift);
            shifts.add(shift);
        }

        List<Application> applications = shifts.stream()
                .map(shift -> Application.builder().user(user).shift(shift).build())
                .toList();

        return applicationRepository.saveAll(applications).stream()
                .map(ApplicationResponse::from)
                .toList();
    }

    private void validateApplication(User user, Shift shift) {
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
    }

    private static String formatShiftDate(Shift shift) {
        return shift.getShiftDate().format(DateTimeFormatter.ofPattern("M월 d일", Locale.KOREA));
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
