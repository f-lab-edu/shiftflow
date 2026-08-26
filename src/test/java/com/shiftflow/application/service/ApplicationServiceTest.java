package com.shiftflow.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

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
        ApplicationCreateRequest request = new ApplicationCreateRequest(10L);

        when(userService.getUserEntity(userId)).thenReturn(user);
        when(shiftService.getShiftEntity(10L)).thenReturn(openShift);
        when(applicationRepository.existsByUserIdAndShiftIdAndStatusIn(
                userId, 10L, List.of(ApplicationStatus.PENDING, ApplicationStatus.APPROVED)))
                .thenReturn(false);
        when(applicationRepository.save(any(Application.class))).thenAnswer(invocation -> invocation.getArgument(0));

        // when
        ApplicationResponse response = applicationService.apply(userId, request);

        // then
        assertThat(response.userId()).isEqualTo(1L);
        assertThat(response.shiftId()).isEqualTo(10L);
        assertThat(response.status()).isEqualTo(ApplicationStatus.PENDING);
        verify(applicationRepository).save(any(Application.class));
    }

    @Test
    void apply_모집마감된_Shift면_예외가_발생한다() {
        // given
        Long userId = 1L;
        ApplicationCreateRequest request = new ApplicationCreateRequest(10L);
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
        ApplicationCreateRequest request = new ApplicationCreateRequest(10L);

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
}
