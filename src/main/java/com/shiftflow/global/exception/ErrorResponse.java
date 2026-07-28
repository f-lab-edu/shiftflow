package com.shiftflow.global.exception;

import java.util.List;

public record ErrorResponse(String message, List<FieldError> errors) {

    public static ErrorResponse of(String message) {
        return new ErrorResponse(message, List.of());
    }

    public static ErrorResponse of(String message, List<FieldError> errors) {
        return new ErrorResponse(message, errors);
    }

    public record FieldError(String field, String reason) {
    }
}