package com.shiftflow.shift.dto;

import java.time.LocalDate;
import java.time.LocalTime;

import com.shiftflow.shift.entity.Shift;
import com.shiftflow.shift.entity.ShiftType;
import com.shiftflow.workplace.entity.Workplace;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record ShiftCreateRequest(

        @NotNull(message = "지점은 필수입니다.")
        Long workplaceId,

        @NotNull(message = "근무일은 필수입니다.")
        LocalDate shiftDate,

        @NotNull(message = "근무 유형은 필수입니다.")
        ShiftType shiftType,

        @NotNull(message = "근무 시작 시각은 필수입니다.")
        LocalTime startTime,

        @NotNull(message = "근무 종료 시각은 필수입니다.")
        LocalTime endTime,

        @NotNull(message = "모집 인원은 필수입니다.")
        @Min(value = 1, message = "모집 인원은 1명 이상이어야 합니다.")
        Integer recruitCount,

        @NotNull(message = "기본 시급은 필수입니다.")
        Integer baseHourlyWage
) {

    public Shift toEntity(Workplace workplace) {
        return Shift.builder()
                .workplace(workplace)
                .shiftDate(shiftDate)
                .shiftType(shiftType)
                .startTime(startTime)
                .endTime(endTime)
                .recruitCount(recruitCount)
                .baseHourlyWage(baseHourlyWage)
                .build();
    }
}
