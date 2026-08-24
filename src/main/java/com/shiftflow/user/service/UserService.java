package com.shiftflow.user.service;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.shiftflow.global.exception.DuplicateResourceException;
import com.shiftflow.global.exception.InvalidCredentialsException;
import com.shiftflow.global.exception.ResourceNotFoundException;
import com.shiftflow.global.security.JwtProvider;
import com.shiftflow.user.dto.LoginRequest;
import com.shiftflow.user.dto.LoginResponse;
import com.shiftflow.user.dto.SignupRequest;
import com.shiftflow.user.entity.Role;
import com.shiftflow.user.entity.User;
import com.shiftflow.user.repository.UserRepository;
import com.shiftflow.workplace.entity.Workplace;
import com.shiftflow.workplace.repository.WorkplaceRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository userRepository;
    private final WorkplaceRepository workplaceRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtProvider jwtProvider;

    @Transactional
    public Long signup(SignupRequest request) {
        if (userRepository.existsByPhoneNumber(request.phoneNumber())) {
            throw new DuplicateResourceException("이미 가입된 휴대폰 번호입니다.");
        }

        Workplace defaultWorkplace = workplaceRepository.findById(request.defaultWorkplaceId())
                .orElseThrow(() -> new ResourceNotFoundException("존재하지 않는 근무지입니다."));

        User user = User.builder()
                .phoneNumber(request.phoneNumber())
                .password(passwordEncoder.encode(request.password())) // 암호화
                .name(request.name())
                .birthDate(request.birthDate())
                .address(request.address())
                .gender(request.gender())
                .memberType(request.memberType())
                .role(Role.USER)
                .defaultWorkplace(defaultWorkplace)
                .build();

        return userRepository.save(user).getId();
    }

    @Transactional(readOnly = true)
    public LoginResponse login(LoginRequest request) {
        User user = userRepository.findByPhoneNumber(request.phoneNumber())
                .orElseThrow(() -> new ResourceNotFoundException("존재하지 않는 사용자입니다."));

        if (!passwordEncoder.matches(request.password(), user.getPassword())) {
            throw new InvalidCredentialsException("비밀번호가 일치하지 않습니다.");
        }

        String accessToken = jwtProvider.createAccessToken(user.getId(), user.getRole());
        return new LoginResponse(accessToken);
    }

    // User Entity를 그대로 반환하는 내부용 메서드 (다른 도메인 서비스에서 사용)
    @Transactional(readOnly = true)
    public User getUserEntity(Long userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("존재하지 않는 사용자입니다."));
    }
}