package com.shiftflow.penalty.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.shiftflow.penalty.entity.Penalty;

public interface PenaltyRepository extends JpaRepository<Penalty, Long> {
}
