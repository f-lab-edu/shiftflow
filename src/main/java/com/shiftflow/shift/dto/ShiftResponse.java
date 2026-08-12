package com.shiftflow.shift.dto;

import java.time.LocalDate;
import java.time.LocalTime;

import com.shiftflow.shift.entity.Shift;
import com.shiftflow.shift.entity.ShiftStatus;
import com.shiftflow.shift.entity.ShiftType;

public record ShiftResponse(
        Long id,
        Long workplaceId,
        String workplaceName,
        LocalDate shiftDate,
        ShiftType shiftType,
        LocalTime startTime,
        LocalTime endTime,
        Integer recruitCount,
        Integer baseHourlyWage,
        ShiftStatus status
) {

    public static ShiftResponse from(Shift shift) {
        return new ShiftResponse(
                shift.getId(),
                shift.getWorkplace().getId(),
                shift.getWorkplace().getName(),
                shift.getShiftDate(),
                shift.getShiftType(),
                shift.getStartTime(),
                shift.getEndTime(),
                shift.getRecruitCount(),
                shift.getBaseHourlyWage(),
                shift.getStatus()
        );
    }
}
