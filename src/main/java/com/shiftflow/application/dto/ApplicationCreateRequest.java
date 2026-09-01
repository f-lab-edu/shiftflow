package com.shiftflow.application.dto;

import java.util.List;

import jakarta.validation.constraints.NotEmpty;

public record ApplicationCreateRequest(

        @NotEmpty(message = "근무 ID 목록은 필수입니다.")
        List<Long> shiftIds
) {
}
