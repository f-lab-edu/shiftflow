package com.shiftflow.shift.controller;

import java.net.URI;
import java.time.LocalDate;
import java.util.List;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.shiftflow.shift.dto.ShiftCreateRequest;
import com.shiftflow.shift.dto.ShiftResponse;
import com.shiftflow.shift.service.ShiftService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/shifts")
@RequiredArgsConstructor
public class ShiftController {

    private final ShiftService shiftService;

    @PostMapping
    public ResponseEntity<ShiftResponse> createShift(@Valid @RequestBody ShiftCreateRequest request) {
        ShiftResponse response = shiftService.createShift(request);

        return ResponseEntity.status(HttpStatus.CREATED)
                .location(URI.create("/api/shifts/" + response.id()))
                .body(response);
    }

    @GetMapping
    public ResponseEntity<List<ShiftResponse>> getShifts(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam(required = false) Long workplaceId
    ) {
        return ResponseEntity.ok(shiftService.getShifts(date, workplaceId));
    }
}
