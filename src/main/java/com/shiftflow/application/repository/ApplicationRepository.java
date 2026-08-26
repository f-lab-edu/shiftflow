package com.shiftflow.application.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.shiftflow.application.entity.Application;
import com.shiftflow.application.entity.ApplicationStatus;

public interface ApplicationRepository extends JpaRepository<Application, Long> {

    boolean existsByUserIdAndShiftIdAndStatusIn(Long userId, Long shiftId, List<ApplicationStatus> statuses);

    List<Application> findAllByUserId(Long userId);
}
