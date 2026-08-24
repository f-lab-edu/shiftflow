package com.shiftflow.application.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;

import com.shiftflow.application.entity.Application;
import com.shiftflow.application.entity.ApplicationStatus;
import com.shiftflow.shift.entity.ShiftType;

public record ApplicationResponse(
        Long id,
        Long userId,
        Long shiftId,
        String workplaceName,
        LocalDate shiftDate,
        ShiftType shiftType,
        ApplicationStatus status,
        LocalDateTime appliedAt
) {

    public static ApplicationResponse from(Application application) {
        return new ApplicationResponse(
                application.getId(),
                application.getUser().getId(),
                application.getShift().getId(),
                application.getShift().getWorkplace().getName(),
                application.getShift().getShiftDate(),
                application.getShift().getShiftType(),
                application.getStatus(),
                application.getAppliedAt()
        );
    }
}
