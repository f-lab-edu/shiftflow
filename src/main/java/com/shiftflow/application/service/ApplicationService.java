package com.shiftflow.application.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.shiftflow.application.dto.ApplicationCreateRequest;
import com.shiftflow.application.dto.ApplicationResponse;
import com.shiftflow.application.entity.Application;
import com.shiftflow.application.entity.ApplicationStatus;
import com.shiftflow.application.repository.ApplicationRepository;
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
    private final UserService userService;
    private final ShiftService shiftService;

    @Transactional
    public ApplicationResponse apply(Long userId, ApplicationCreateRequest request) {
        User user = userService.getUserEntity(userId);
        Shift shift = shiftService.getShiftEntity(request.shiftId());
        // 모집상태검사
        if (shift.getStatus() != ShiftStatus.OPEN) {
            throw new IllegalStateException("모집이 마감된 근무입니다.");
        }
        // 중복검사
        boolean alreadyApplied = applicationRepository.existsByUserIdAndShiftIdAndStatusIn(
                userId, request.shiftId(), List.of(ApplicationStatus.PENDING, ApplicationStatus.APPROVED));

        if (alreadyApplied) {
            throw new IllegalStateException("이미 신청한 근무입니다.");
        }

        Application application = Application.builder()
                .user(user)
                .shift(shift)
                .build();

        return ApplicationResponse.from(applicationRepository.save(application));
    }
}
