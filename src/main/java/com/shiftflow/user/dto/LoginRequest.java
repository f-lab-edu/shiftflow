package com.shiftflow.user.dto;

import jakarta.validation.constraints.NotBlank;

public record LoginRequest(

        @NotBlank(message = "휴대폰 번호는 필수입니다.")
        String phoneNumber,

        @NotBlank(message = "비밀번호는 필수입니다.")
        String password
) {
}