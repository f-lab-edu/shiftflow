package com.shiftflow.penalty.entity;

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
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

// createdAt이 패널티 발생 시각 역할을 함.
// 나중에 우선순위 점수 계산 시 "최근 3개월 이내" 필터링 기준으로 사용될 예정.
@Getter
@Entity
@Table(name = "penalties")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor(access = AccessLevel.PRIVATE)
@Builder(access = AccessLevel.PRIVATE)
public class Penalty extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    // 이 패널티가 어느 근무신청 건 때문에 발생했는지 추적하는 용도
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "shift_id", nullable = false)
    private Shift shift;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private PenaltyType type;

    @Column(nullable = false)
    private Integer score;

    public static Penalty forCancelBeforeConfirm(User user, Shift shift) {
        return Penalty.builder()
                .user(user)
                .shift(shift)
                .type(PenaltyType.CANCEL_BEFORE_CONFIRM)
                .score(-20)
                .build();
    }

    public static Penalty forCancelAfterConfirm(User user, Shift shift) {
        return Penalty.builder()
                .user(user)
                .shift(shift)
                .type(PenaltyType.CANCEL_AFTER_CONFIRM)
                .score(-30)
                .build();
    }

    // TODO: 노쇼용 forNoshow(User user, Shift shift)는 관리자 기능 만들 때 추가 예정
}
