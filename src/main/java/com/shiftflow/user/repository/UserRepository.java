package com.shiftflow.user.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.shiftflow.user.entity.User;

public interface UserRepository extends JpaRepository<User, Long> {

    boolean existsByPhoneNumber(String phoneNumber);
}