package com.shiftflow.workplace.dto;

import com.shiftflow.workplace.entity.Workplace;

public record WorkplaceResponse(Long id, String code, String name, String address) {

    public static WorkplaceResponse from(Workplace workplace) {
        return new WorkplaceResponse(
                workplace.getId(),
                workplace.getCode(),
                workplace.getName(),
                workplace.getAddress()
        );
    }
}
