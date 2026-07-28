package com.shiftflow.user.dto;

import java.time.LocalDate;

import com.shiftflow.user.entity.Gender;
import com.shiftflow.user.entity.MemberType;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

public record SignupRequest(

        @NotBlank(message = "휴대폰 번호는 필수입니다.")
        String phoneNumber,

        @NotBlank(message = "비밀번호는 필수입니다.")
        @Pattern(
                regexp = "^(?=.*[A-Za-z])(?=.*\\d)(?=.*[^A-Za-z0-9]).{8,}$",
                message = "비밀번호는 영문, 숫자, 특수문자를 각 1개 이상 포함해 8자 이상이어야 합니다."
        )
        String password,

        @NotBlank(message = "이름은 필수입니다.")
        @Pattern(regexp = "^[가-힣A-Z]+$", message = "이름은 한글 또는 영문 대문자만 입력할 수 있습니다.")
        String name,

        @NotNull(message = "생년월일은 필수입니다.")
        LocalDate birthDate,

        @NotNull(message = "성별은 필수입니다.")
        Gender gender,

        @NotBlank(message = "주소는 필수입니다.")
        String address,

        @NotNull(message = "근무 형태는 필수입니다.")
        MemberType memberType,

        @NotNull(message = "기본 근무지는 필수입니다.")
        Long defaultWorkplaceId
) {
}