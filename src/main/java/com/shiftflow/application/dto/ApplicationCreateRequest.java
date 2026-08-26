package com.shiftflow.application.dto;

import jakarta.validation.constraints.NotNull;

public record ApplicationCreateRequest(

        @NotNull(message = "근무 ID는 필수입니다.")
        Long shiftId
) {
}
