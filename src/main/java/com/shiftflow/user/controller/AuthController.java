package com.shiftflow.user.controller;

import java.net.URI;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.shiftflow.user.dto.LoginRequest;
import com.shiftflow.user.dto.LoginResponse;
import com.shiftflow.user.dto.SignupRequest;
import com.shiftflow.user.service.UserService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final UserService userService;

    @PostMapping("/signup")
    public ResponseEntity<Void> signup(@Valid @RequestBody SignupRequest request) {
        Long userId = userService.signup(request);

        return ResponseEntity.status(HttpStatus.CREATED)
                .location(URI.create("/api/users/" + userId))
                .build();
    }

    @PostMapping("/login")
    public ResponseEntity<LoginResponse> login(@Valid @RequestBody LoginRequest request) {
        LoginResponse response = userService.login(request);

        return ResponseEntity.ok(response);
    }

    // Access Token만 쓰는 구조라 서버가 별도로 무효화할 상태가 없음 — 클라이언트가 토큰을 삭제하면 로그아웃됨.
    // TODO: Refresh Token 도입 시, 여기서 저장된 Refresh Token을 무효화하는 로직 추가 예정
    @PostMapping("/logout")
    public ResponseEntity<Void> logout() {
        return ResponseEntity.ok().build();
    }
}