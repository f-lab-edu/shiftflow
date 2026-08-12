package com.shiftflow.workplace.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.shiftflow.user.entity.Role;
import com.shiftflow.workplace.dto.WorkplaceResponse;
import com.shiftflow.workplace.service.WorkplaceService;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/workplaces")
@RequiredArgsConstructor
public class WorkplaceController {

    private final WorkplaceService workplaceService;

    @GetMapping
    public ResponseEntity<List<WorkplaceResponse>> getWorkplaces() {
        Role role = getCurrentRole();

        return ResponseEntity.ok(workplaceService.getWorkplaces(role));
    }

    // JwtAuthenticationFilter가 principal에는 userId만, role은 GrantedAuthority("ROLE_*")로 담아두므로
    // SecurityContext의 authorities에서 role을 꺼내온다.
    private Role getCurrentRole() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        String authority = authentication.getAuthorities().iterator().next().getAuthority();

        return Role.valueOf(authority.replace("ROLE_", ""));
    }
}
