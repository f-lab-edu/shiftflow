package com.shiftflow.application.controller;

import java.net.URI;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.shiftflow.application.dto.ApplicationCreateRequest;
import com.shiftflow.application.dto.ApplicationResponse;
import com.shiftflow.application.service.ApplicationService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/applications")
@RequiredArgsConstructor
public class ApplicationController {

    private final ApplicationService applicationService;

    @PostMapping
    public ResponseEntity<ApplicationResponse> apply(@Valid @RequestBody ApplicationCreateRequest request) {
        Long userId = getCurrentUserId();
        ApplicationResponse response = applicationService.apply(userId, request);

        return ResponseEntity.status(HttpStatus.CREATED)
                .location(URI.create("/api/applications/" + response.id()))
                .body(response);
    }

    // JwtAuthenticationFilter가 principal에 userId(Long)를 담아두므로 그대로 꺼내온다.
    private Long getCurrentUserId() {
        return (Long) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
    }
}
