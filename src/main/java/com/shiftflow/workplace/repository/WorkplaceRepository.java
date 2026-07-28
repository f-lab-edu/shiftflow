package com.shiftflow.workplace.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.shiftflow.workplace.entity.Workplace;

public interface WorkplaceRepository extends JpaRepository<Workplace, Long> {
}