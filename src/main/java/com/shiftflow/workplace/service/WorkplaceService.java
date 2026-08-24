package com.shiftflow.workplace.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.shiftflow.global.exception.ResourceNotFoundException;
import com.shiftflow.user.entity.Role;
import com.shiftflow.workplace.dto.WorkplaceResponse;
import com.shiftflow.workplace.entity.Workplace;
import com.shiftflow.workplace.repository.WorkplaceRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class WorkplaceService {

    private final WorkplaceRepository workplaceRepository;

    @Transactional(readOnly = true)
    public List<WorkplaceResponse> getWorkplaces(Role role) {
        List<Workplace> workplaces = role == Role.ADMIN
                ? workplaceRepository.findAll()
                : workplaceRepository.findAllByIsActiveTrue();

        return workplaces.stream()
                .map(WorkplaceResponse::from)
                .toList();
    }

    // Workplace Entity를 그대로 반환하는 내부용 메서드 (다른 도메인 서비스에서 사용)
    @Transactional(readOnly = true)
    public Workplace getWorkplaceEntity(Long workplaceId) {
        return workplaceRepository.findById(workplaceId)
                .orElseThrow(() -> new ResourceNotFoundException("존재하지 않는 근무지입니다."));
    }
}
