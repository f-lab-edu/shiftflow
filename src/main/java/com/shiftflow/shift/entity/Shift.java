package com.shiftflow.shift.entity;

import java.time.LocalDate;
import java.time.LocalTime;

import com.shiftflow.global.entity.BaseEntity;
import com.shiftflow.workplace.entity.Workplace;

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
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@Entity
@Table(name = "shifts")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Builder
public class Shift extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "workplace_id", nullable = false)
    private Workplace workplace;

    @Column(nullable = false)
    private LocalDate shiftDate;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ShiftType shiftType;

    @Column(nullable = false)
    private LocalTime startTime;

    @Column(nullable = false)
    private LocalTime endTime;

    @Column(nullable = false)
    private Integer recruitCount;

    // 추가수당은 포함하지 않은 기본 시급. 근무유형별 추가수당 계산은 나중에 별도 로직에서 처리 예정.
    @Column(nullable = false)
    private Integer baseHourlyWage;

    @Builder.Default
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ShiftStatus status = ShiftStatus.OPEN;

    @Builder
    private Shift(Long id, Workplace workplace, LocalDate shiftDate, ShiftType shiftType, LocalTime startTime,
                  LocalTime endTime, Integer recruitCount, Integer baseHourlyWage, ShiftStatus status) {
        validateRecruitCount(recruitCount);
        validateTimeRange(startTime, endTime);

        this.id = id;
        this.workplace = workplace;
        this.shiftDate = shiftDate;
        this.shiftType = shiftType;
        this.startTime = startTime;
        this.endTime = endTime;
        this.recruitCount = recruitCount;
        this.baseHourlyWage = baseHourlyWage;
        this.status = status;
    }

    public void updateInfo(LocalDate shiftDate, ShiftType shiftType, LocalTime startTime, LocalTime endTime,
                            Integer recruitCount, Integer baseHourlyWage) {
        validateTimeRange(startTime, endTime);

        this.shiftDate = shiftDate;
        this.shiftType = shiftType;
        this.startTime = startTime;
        this.endTime = endTime;
        this.recruitCount = recruitCount;
        this.baseHourlyWage = baseHourlyWage;
    }

    // FSD-7.2.3 모집 마감 처리
    public void close() {
        this.status = ShiftStatus.CLOSED;
    }

    // FSD-7.3.1 TO 수정. 자동승급/대기열 로직과 연동될 예정.
    public void changeRecruitCount(Integer recruitCount) {
        validateRecruitCount(recruitCount);

        this.recruitCount = recruitCount;
    }

    private static void validateRecruitCount(Integer recruitCount) {
        if (recruitCount == null || recruitCount < 1) {
            throw new IllegalArgumentException("모집 인원은 1명 이상이어야 합니다.");
        }
    }

    // endTime이 startTime보다 이른 경우(예: 18:00~01:00)는 다음날 종료로 간주하는 정상 케이스라 에러 처리하지 않음
    private static void validateTimeRange(LocalTime startTime, LocalTime endTime) {
        if (startTime == null || endTime == null) {
            throw new IllegalArgumentException("근무 시작 시각과 종료 시각은 필수입니다.");
        }
        if (startTime.equals(endTime)) {
            throw new IllegalArgumentException("근무 시작 시각과 종료 시각은 같을 수 없습니다.");
        }
    }
}
