package com.shiftflow.application.repository;

import java.time.LocalDate;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.shiftflow.application.entity.Application;
import com.shiftflow.application.entity.ApplicationStatus;
import com.shiftflow.shift.entity.Shift;

public interface ApplicationRepository extends JpaRepository<Application, Long> {

    boolean existsByUserIdAndShiftIdAndStatusIn(Long userId, Long shiftId, List<ApplicationStatus> statuses);

    List<Application> findAllByUserId(Long userId);

    // BR-07: 주(일~토) 단위 신청 개수 제한 검증용
    long countByUserIdAndShift_ShiftDateBetweenAndStatusIn(
            Long userId, LocalDate startDate, LocalDate endDate, List<ApplicationStatus> statuses);

    // BR-08: 연속 10일 제한 검증용 - 기간 내 신청된 근무일 목록 조회.
    // "ShiftDate"가 Application의 직접 프로퍼티가 아니라 파생 쿼리 이름만으로는 프로젝션이 안 되어 @Query로 작성.
    @Query("SELECT a.shift.shiftDate FROM Application a "
            + "WHERE a.user.id = :userId AND a.shift.shiftDate BETWEEN :startDate AND :endDate "
            + "AND a.status IN :statuses")
    List<LocalDate> findShiftDateByUserIdAndShift_ShiftDateBetweenAndStatusIn(
            @Param("userId") Long userId, @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate, @Param("statuses") List<ApplicationStatus> statuses);

    // BR-09: 11시간 휴식 제한 검증용 - 기간 내 신청된 Shift 목록 조회
    @Query("SELECT a.shift FROM Application a "
            + "WHERE a.user.id = :userId AND a.shift.shiftDate BETWEEN :startDate AND :endDate "
            + "AND a.status IN :statuses")
    List<Shift> findShiftsByUserIdAndShift_ShiftDateBetweenAndStatusIn(
            @Param("userId") Long userId, @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate, @Param("statuses") List<ApplicationStatus> statuses);
}
