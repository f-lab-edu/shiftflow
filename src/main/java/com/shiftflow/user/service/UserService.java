package com.shiftflow.user.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.shiftflow.global.exception.DuplicateResourceException;
import com.shiftflow.global.exception.ResourceNotFoundException;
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

    @Transactional
    public Long signup(SignupRequest request) {
        if (userRepository.existsByPhoneNumber(request.phoneNumber())) {
            throw new DuplicateResourceException("이미 가입된 휴대폰 번호입니다.");
        }

        Workplace defaultWorkplace = workplaceRepository.findById(request.defaultWorkplaceId())
                .orElseThrow(() -> new ResourceNotFoundException("존재하지 않는 근무지입니다."));

        User user = User.builder()
                .phoneNumber(request.phoneNumber())
                // TODO: Spring Security PasswordEncoder 도입 후 암호화하여 저장할 예정
                .password(request.password())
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
}