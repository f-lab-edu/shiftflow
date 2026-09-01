package com.shiftflow.application.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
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
    public ResponseEntity<List<ApplicationResponse>> apply(@Valid @RequestBody ApplicationCreateRequest request) {
        Long userId = getCurrentUserId();
        List<ApplicationResponse> responses = applicationService.apply(userId, request);

        return ResponseEntity.status(HttpStatus.CREATED).body(responses);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> cancel(@PathVariable Long id) {
        Long userId = getCurrentUserId();
        applicationService.cancel(userId, id);

        return ResponseEntity.ok().build();
    }

    @GetMapping("/me")
    public ResponseEntity<List<ApplicationResponse>> getMyApplications() {
        Long userId = getCurrentUserId();

        return ResponseEntity.ok(applicationService.getMyApplications(userId));
    }

    // JwtAuthenticationFilter가 principal에 userId(Long)를 담아두므로 그대로 꺼내온다.
    private Long getCurrentUserId() {
        return (Long) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
    }
}
