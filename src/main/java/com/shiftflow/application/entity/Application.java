package com.shiftflow.application.entity;

import java.time.LocalDateTime;

import com.shiftflow.global.entity.BaseEntity;
import com.shiftflow.shift.entity.Shift;
import com.shiftflow.user.entity.User;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@Entity
@Table(name = "applications", uniqueConstraints = {
        // FSD-3.1.1 BR-03: 동일 user가 동일 shift에 중복 신청하는 것을 방지
        @UniqueConstraint(columnNames = {"user_id", "shift_id"})
})
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor(access = AccessLevel.PRIVATE)
@Builder
public class Application extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "shift_id", nullable = false)
    private Shift shift;

    @Builder.Default
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ApplicationStatus status = ApplicationStatus.PENDING;

    @Builder.Default
    @Column(nullable = false)
    private LocalDateTime appliedAt = LocalDateTime.now();

    // 배정 로직에서 계산되어 채워짐
    @Column
    private Integer priorityScore;

    public void approve() {
        if (status != ApplicationStatus.PENDING) {
            throw new IllegalStateException("대기 중인 신청만 승인할 수 있습니다.");
        }
        this.status = ApplicationStatus.APPROVED;
    }

    public void reject() {
        if (status != ApplicationStatus.PENDING) {
            throw new IllegalStateException("대기 중인 신청만 미선정 처리할 수 있습니다.");
        }
        this.status = ApplicationStatus.REJECTED;
    }

    // FSD-3.2.1: 근무 시작 전까지만 취소 가능, 이미 취소/거절된 건 재취소 불가
    public void cancel() {
        if (status != ApplicationStatus.PENDING && status != ApplicationStatus.APPROVED) {
            throw new IllegalStateException("대기 또는 승인 상태인 신청만 취소할 수 있습니다.");
        }
        this.status = ApplicationStatus.CANCELLED;
    }

    public void assignPriorityScore(Integer score) {
        this.priorityScore = score;
    }
}