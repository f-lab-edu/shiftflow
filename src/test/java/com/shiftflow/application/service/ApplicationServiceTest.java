package com.shiftflow.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.temporal.TemporalAdjusters;
import java.util.List;
import java.util.Optional;

import com.shiftflow.workplace.service.WorkplaceService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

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
import com.shiftflow.shift.entity.ShiftType;
import com.shiftflow.shift.service.ShiftService;
import com.shiftflow.user.entity.User;
import com.shiftflow.user.service.UserService;
import com.shiftflow.workplace.entity.Workplace;

@ExtendWith(MockitoExtension.class)
class ApplicationServiceTest {

    @Mock
    private ApplicationRepository applicationRepository;

    @Mock
    private PenaltyRepository penaltyRepository;

    @Mock
    private UserService userService;

    @Mock
    private ShiftService shiftService;

    @Mock
    private WorkplaceService workplaceService;

    @InjectMocks
    private ApplicationService applicationService;

    private User user;
    private Shift openShift;

    @BeforeEach
    void setUp() {
        user = User.builder().id(1L).build();

        Workplace workplace = Workplace.builder().id(100L).name("야탑1캠프").build();
        openShift = Shift.builder()
                .id(10L)
                .workplace(workplace)
                .shiftDate(LocalDate.of(2026, 9, 1))
                .shiftType(ShiftType.DAY)
                .startTime(LocalTime.of(9, 0))
                .endTime(LocalTime.of(18, 0))
                .recruitCount(3)
                .baseHourlyWage(10000)
                .status(ShiftStatus.OPEN)
                .build();
    }

    @Test
    void apply_정상_신청이면_Application이_생성된다() {
        // given
        Long userId = 1L;
        ApplicationCreateRequest request = new ApplicationCreateRequest(List.of(10L));

        when(userService.getUserEntity(userId)).thenReturn(user);
        when(shiftService.getShiftEntity(10L)).thenReturn(openShift);
        when(applicationRepository.existsByUserIdAndShiftIdAndStatusIn(
                userId, 10L, List.of(ApplicationStatus.PENDING, ApplicationStatus.APPROVED)))
                .thenReturn(false);
        when(applicationRepository.save(any(Application.class))).thenAnswer(invocation -> invocation.getArgument(0));

        // when
        List<ApplicationResponse> response = applicationService.apply(userId, request);

// then
        assertThat(response).hasSize(1);   // 먼저 리스트 크기 확인

        ApplicationResponse result = response.get(0);   // 0번째(첫 번째) 요소를 꺼냄
        assertThat(result.userId()).isEqualTo(userId);       // 3L
        assertThat(result.status()).isEqualTo(ApplicationStatus.PENDING);
        verify(applicationRepository).save(any(Application.class));
    }

    @Test
    void apply_모집마감된_Shift면_예외가_발생한다() {
        // given
        Long userId = 1L;
        ApplicationCreateRequest request = new ApplicationCreateRequest(List.of(10L));
        Shift closedShift = Shift.builder()
                .id(10L)
                .workplace(openShift.getWorkplace())
                .shiftDate(LocalDate.of(2026, 9, 1))
                .shiftType(ShiftType.DAY)
                .startTime(LocalTime.of(9, 0))
                .endTime(LocalTime.of(18, 0))
                .recruitCount(3)
                .baseHourlyWage(10000)
                .status(ShiftStatus.CLOSED)
                .build();

        when(userService.getUserEntity(userId)).thenReturn(user);
        when(shiftService.getShiftEntity(10L)).thenReturn(closedShift);

        // when & then
        assertThatThrownBy(() -> applicationService.apply(userId, request))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("모집이 마감된 근무입니다.");
        verify(applicationRepository, never()).save(any());
    }

    @Test
    void apply_이미_신청한_이력이_있으면_예외가_발생한다() {
        // given
        Long userId = 1L;
        ApplicationCreateRequest request = new ApplicationCreateRequest(List.of(10L));

        when(userService.getUserEntity(userId)).thenReturn(user);
        when(shiftService.getShiftEntity(10L)).thenReturn(openShift);
        when(applicationRepository.existsByUserIdAndShiftIdAndStatusIn(
                userId, 10L, List.of(ApplicationStatus.PENDING, ApplicationStatus.APPROVED)))
                .thenReturn(true);

        // when & then
        assertThatThrownBy(() -> applicationService.apply(userId, request))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("이미 신청한 근무입니다.");
        verify(applicationRepository, never()).save(any());
    }

    @Test
    void cancel_PENDING_상태면_취소되고_확정전_취소_패널티가_저장된다() {
        // given
        Long userId = 1L;
        Long applicationId = 5L;
        Application application = Application.builder()
                .id(applicationId)
                .user(user)
                .shift(openShift)
                .status(ApplicationStatus.PENDING)
                .build();

        when(applicationRepository.findById(applicationId)).thenReturn(Optional.of(application));

        // when
        applicationService.cancel(userId, applicationId);

        // then
        assertThat(application.getStatus()).isEqualTo(ApplicationStatus.CANCELLED);

        ArgumentCaptor<Penalty> penaltyCaptor = ArgumentCaptor.forClass(Penalty.class);
        verify(penaltyRepository).save(penaltyCaptor.capture());
        assertThat(penaltyCaptor.getValue().getType()).isEqualTo(PenaltyType.CANCEL_BEFORE_CONFIRM);
        assertThat(penaltyCaptor.getValue().getScore()).isEqualTo(-20);
    }

    @Test
    void cancel_APPROVED_상태면_취소되고_확정후_취소_패널티가_저장된다() {
        // given
        Long userId = 1L;
        Long applicationId = 5L;
        Application application = Application.builder()
                .id(applicationId)
                .user(user)
                .shift(openShift)
                .status(ApplicationStatus.APPROVED)
                .build();

        when(applicationRepository.findById(applicationId)).thenReturn(Optional.of(application));

        // when
        applicationService.cancel(userId, applicationId);

        // then
        assertThat(application.getStatus()).isEqualTo(ApplicationStatus.CANCELLED);

        ArgumentCaptor<Penalty> penaltyCaptor = ArgumentCaptor.forClass(Penalty.class);
        verify(penaltyRepository).save(penaltyCaptor.capture());
        assertThat(penaltyCaptor.getValue().getType()).isEqualTo(PenaltyType.CANCEL_AFTER_CONFIRM);
        assertThat(penaltyCaptor.getValue().getScore()).isEqualTo(-50);
    }

    @Test
    void cancel_CANCELLED_상태면_예외가_발생한다() {
        // given
        Long userId = 1L;
        Long applicationId = 5L;
        Application application = Application.builder()
                .id(applicationId)
                .user(user)
                .shift(openShift)
                .status(ApplicationStatus.CANCELLED)
                .build();

        when(applicationRepository.findById(applicationId)).thenReturn(Optional.of(application));

        // when & then
        assertThatThrownBy(() -> applicationService.cancel(userId, applicationId))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("취소할 수 없는 상태입니다.");
        verify(penaltyRepository, never()).save(any());
    }

    @Test
    void cancel_REJECTED_상태면_예외가_발생한다() {
        // given
        Long userId = 1L;
        Long applicationId = 5L;
        Application application = Application.builder()
                .id(applicationId)
                .user(user)
                .shift(openShift)
                .status(ApplicationStatus.REJECTED)
                .build();

        when(applicationRepository.findById(applicationId)).thenReturn(Optional.of(application));

        // when & then
        assertThatThrownBy(() -> applicationService.cancel(userId, applicationId))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("취소할 수 없는 상태입니다.");
        verify(penaltyRepository, never()).save(any());
    }

    @Test
    void cancel_본인이_아닌_사용자가_취소하면_예외가_발생한다() {
        // given
        Long applicationId = 5L;
        Long otherUserId = 2L;
        Application application = Application.builder()
                .id(applicationId)
                .user(user)
                .shift(openShift)
                .status(ApplicationStatus.PENDING)
                .build();

        when(applicationRepository.findById(applicationId)).thenReturn(Optional.of(application));

        // when & then
        assertThatThrownBy(() -> applicationService.cancel(otherUserId, applicationId))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("본인의 신청만 취소할 수 있습니다.");
        verify(penaltyRepository, never()).save(any());
    }

    @Test
    void cancel_존재하지_않는_신청이면_예외가_발생한다() {
        // given
        Long userId = 1L;
        Long applicationId = 999L;

        when(applicationRepository.findById(applicationId)).thenReturn(Optional.empty());

        // when & then
        assertThatThrownBy(() -> applicationService.cancel(userId, applicationId))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("존재하지 않는 신청입니다.");
        verify(penaltyRepository, never()).save(any());
    }

    @Test
    void 같은_근무지_같은날짜_같은근무유형_취소이력있으면_재신청_거부() {
        // given
        long userId = 3L;
        long shiftId = 8L;
        ApplicationCreateRequest request = new ApplicationCreateRequest(List.of(shiftId));


        assertThatThrownBy(() -> applicationService.apply(userId, request))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("취소한 근무는 동일 조건(근무지/날짜/근무유형)으로 재신청할 수 없습니다.");

    }

    @Test
    void 같은_근무지_같은날짜_다른근무유형은_재신청_가능() {
        // given
        long userId = 3L;
        long shiftId = 8L;
        long workspaceId = 1L;
        ShiftType shiftType = ShiftType.DAWN;

        User user = User.builder().build();
        Workplace workplace = Workplace.builder().build();
        Shift shift =Shift.builder()
                .workplace(workplace)
                .shiftType(shiftType)
                .build();
        // - 취소 이력 조회 시 false 반환하도록 Mock 설정
        given(userService.getUserEntity(userId)).willReturn(user);
        //   (다른 근무유형이니 조건에 안 걸림)

        ApplicationCreateRequest request = new ApplicationCreateRequest(List.of(shiftId));
        // when & then
        // - apply()가 정상적으로 성공하는지 확인
        List<ApplicationResponse> result = applicationService.apply(userId, request);
        assertThat(result).isNotNull();
    }

// 나머지 2개도 같은 패턴으로
    @Test
    void 같은_근무지_다른날짜_같은근무유형은_재신청_가능() {
        Long userId = 3L;
        Long shiftId = 8L;
        Long workplaceId = 1L;
        LocalDate shiftDate = LocalDate.of(2026, 8, 2);
        ShiftType shiftType = ShiftType.DAY;

        User user = User.builder().build();
        Workplace workplace = Workplace.builder().build();
        Shift shift = Shift.builder()
                .shiftType(shiftType)
                .shiftDate(shiftDate)
                .workplace(workplace)
                .recruitCount(1)
                .status(ShiftStatus.OPEN)
                .startTime(LocalTime.of(9,0))
                .endTime(LocalTime.of(12,0))
                .build();

        given(userService.getUserEntity(userId)).willReturn(user);
        given(shiftService.getShiftEntity(shiftId)).willReturn(shift);
        given(applicationRepository.existsByUserIdAndShiftIdAndStatusIn(any(), any(), any())).willReturn(false);
        given(penaltyRepository.existsByUserIdAndShift_WorkplaceIdAndShift_ShiftDateAndShift_ShiftTypeAndTypeIn(
                any(), any(), any(), any(), any()
        )).willReturn(false);

        given(applicationRepository.save(any(Application.class)))
                .willAnswer(invocation -> invocation.getArgument(0));

            ApplicationCreateRequest request = new ApplicationCreateRequest(List.of());
        //when
        List<ApplicationResponse> result = applicationService.apply(userId, request);

        assertThat(result).isNotNull();

    }

    @Test
    void 근무일_1개_신청시_통과() {
        Long userId = 3L;
        Long shiftId = 8L;
        Long workplaceId = 1L;
        LocalDate shiftDate = LocalDate.of(2026, 8, 2);
        ShiftType shiftType = ShiftType.DAY;

        User user = User.builder().build();
        Workplace workplace = Workplace.builder().build();
        Shift shift = Shift.builder()
                .shiftType(shiftType)
                .shiftDate(shiftDate)
                .workplace(workplace)
                .recruitCount(1)
                .status(ShiftStatus.OPEN)
                .startTime(LocalTime.of(9,0))
                .endTime(LocalTime.of(18,0))
                .build();

        LocalDate weekStart = shift.getShiftDate().with(TemporalAdjusters.previousOrSame(DayOfWeek.SUNDAY));
        LocalDate weekEnd = shift.getShiftDate().with(TemporalAdjusters.nextOrSame(DayOfWeek.SATURDAY));


        given(userService.getUserEntity(userId)).willReturn(user);
        given(shiftService.getShiftEntity(shiftId)).willReturn(shift);
        given(applicationRepository.countByUserIdAndShift_ShiftDateBetweenAndStatusIn(
                user.getId(), weekStart, weekEnd, List.of(ApplicationStatus.PENDING, ApplicationStatus.APPROVED)))
                .willReturn(0L);
        given(applicationRepository.saveAll(any()))
                .willAnswer(invocation -> invocation.getArgument(0));

        ApplicationCreateRequest request = new ApplicationCreateRequest(List.of(8L));
        List<ApplicationResponse> apply = applicationService.apply(userId, request);
        assertThat(apply).hasSize(1);
    }

    @Test
    void 근무일_여러개_6개이하_신청시_통과() {
        Long userId = 3L;
        Long workplaceId = 1L;
        LocalDate shiftDate = LocalDate.of(2026, 8, 2);
        ShiftType shiftType = ShiftType.DAY;

        User user = User.builder().build();
        Workplace workplace = Workplace.builder().build();
        Shift shift1 = Shift.builder()
                .shiftType(shiftType).shiftDate(LocalDate.of(2026, 8, 2))
                .workplace(workplace).recruitCount(5).status(ShiftStatus.OPEN)
                .startTime(LocalTime.of(9, 0)).endTime(LocalTime.of(18, 0))
                .build();
        Shift shift2 = Shift.builder()
                .shiftType(shiftType).shiftDate(LocalDate.of(2026, 8, 3))
                .workplace(workplace).recruitCount(5).status(ShiftStatus.OPEN)
                .startTime(LocalTime.of(9, 0)).endTime(LocalTime.of(18, 0))
                .build();
        Shift shift3 = Shift.builder()
                .shiftType(shiftType).shiftDate(LocalDate.of(2026, 8, 4))
                .workplace(workplace).recruitCount(5).status(ShiftStatus.OPEN)
                .startTime(LocalTime.of(9, 0)).endTime(LocalTime.of(18, 0))
                .build();

        LocalDate weekStart = shiftDate.with(TemporalAdjusters.previousOrSame(DayOfWeek.SUNDAY));
        LocalDate weekEnd = shiftDate.with(TemporalAdjusters.nextOrSame(DayOfWeek.SATURDAY));


        given(userService.getUserEntity(userId)).willReturn(user);
        given(shiftService.getShiftEntity(8L)).willReturn(shift1);
        given(shiftService.getShiftEntity(9L)).willReturn(shift2);
        given(shiftService.getShiftEntity(18L)).willReturn(shift3);
        given(applicationRepository.countByUserIdAndShift_ShiftDateBetweenAndStatusIn(
                user.getId(), weekStart, weekEnd, List.of(ApplicationStatus.PENDING, ApplicationStatus.APPROVED)))
                .willReturn(3L);
        given(applicationRepository.saveAll(any()))
                .willAnswer(invocation -> invocation.getArgument(0));

        ApplicationCreateRequest request = new ApplicationCreateRequest(List.of(8L, 9L,18L));
        List<ApplicationResponse> apply = applicationService.apply(userId, request);
        assertThat(apply).hasSize(3);
    }

    @Test
    void 여러_근무일_중_6일_초과분_포함되면_실패() {
        Long userId = 3L;
        Long workplaceId = 1L;
        LocalDate shiftDate = LocalDate.of(2026, 8, 2);
        ShiftType shiftType = ShiftType.DAY;

        User user = User.builder().build();
        Workplace workplace = Workplace.builder().build();
        Shift shift1 = Shift.builder()
                .shiftType(shiftType).shiftDate(LocalDate.of(2026, 8, 2))
                .workplace(workplace).recruitCount(5).status(ShiftStatus.OPEN)
                .startTime(LocalTime.of(9, 0)).endTime(LocalTime.of(18, 0))
                .build();
        Shift shift2 = Shift.builder()
                .shiftType(shiftType).shiftDate(LocalDate.of(2026, 8, 3))
                .workplace(workplace).recruitCount(5).status(ShiftStatus.OPEN)
                .startTime(LocalTime.of(9, 0)).endTime(LocalTime.of(18, 0))
                .build();
        Shift shift3 = Shift.builder()
                .shiftType(shiftType).shiftDate(LocalDate.of(2026, 8, 4))
                .workplace(workplace).recruitCount(5).status(ShiftStatus.OPEN)
                .startTime(LocalTime.of(9, 0)).endTime(LocalTime.of(18, 0))
                .build();

        LocalDate weekStart = shiftDate.with(TemporalAdjusters.previousOrSame(DayOfWeek.SUNDAY));
        LocalDate weekEnd = shiftDate.with(TemporalAdjusters.nextOrSame(DayOfWeek.SATURDAY));


        given(userService.getUserEntity(userId)).willReturn(user);
        given(shiftService.getShiftEntity(8L)).willReturn(shift1);
        given(shiftService.getShiftEntity(9L)).willReturn(shift2);
        given(shiftService.getShiftEntity(18L)).willReturn(shift3);
        given(applicationRepository.countByUserIdAndShift_ShiftDateBetweenAndStatusIn(
                user.getId(), weekStart, weekEnd, List.of(ApplicationStatus.PENDING, ApplicationStatus.APPROVED)))
                .willReturn(4L);
        ApplicationCreateRequest request = new ApplicationCreateRequest(List.of(8L, 9L,18L));
        assertThatThrownBy(() -> applicationService.apply(userId, request))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("주 6일을 초과하여 신청할 수 없습니다");
    }



    @Test
    void 이번주_6개_있어도_다음주_근무는_정상_신청() {
        Long userId = 3L;
        Long workplaceId = 1L;
        LocalDate shiftDate = LocalDate.of(2026, 8, 9);
        ShiftType shiftType = ShiftType.DAY;

        User user = User.builder().build();
        Workplace workplace = Workplace.builder().build();
        Shift shift1 = Shift.builder()
                .shiftType(shiftType).shiftDate(LocalDate.of(2026, 8, 9))
                .workplace(workplace).recruitCount(5).status(ShiftStatus.OPEN)
                .startTime(LocalTime.of(9, 0)).endTime(LocalTime.of(18, 0))
                .build();

        LocalDate weekStart2 = shiftDate.with(TemporalAdjusters.previousOrSame(DayOfWeek.SUNDAY));
        LocalDate weekEnd2 = shiftDate.with(TemporalAdjusters.nextOrSame(DayOfWeek.SATURDAY));


        given(userService.getUserEntity(userId)).willReturn(user);
        given(shiftService.getShiftEntity(31L)).willReturn(shift1);
        given(applicationRepository.countByUserIdAndShift_ShiftDateBetweenAndStatusIn(
                user.getId(), weekStart2, weekEnd2, List.of(ApplicationStatus.PENDING, ApplicationStatus.APPROVED)))
                .willReturn(0L);
        given(applicationRepository.saveAll(any()))
                .willAnswer(invocation -> invocation.getArgument(0));

        ApplicationCreateRequest request = new ApplicationCreateRequest(List.of(31L));
        List<ApplicationResponse> apply = applicationService.apply(userId, request);
        assertThat(apply).hasSize(1);
    }
}
