package com.shiftflow.penalty.repository;

import java.time.LocalDate;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.shiftflow.penalty.entity.Penalty;
import com.shiftflow.penalty.entity.PenaltyType;
import com.shiftflow.shift.entity.ShiftType;

public interface PenaltyRepository extends JpaRepository<Penalty, Long> {

    // BR-06: 취소 이력(CANCEL_BEFORE_CONFIRM/CANCEL_AFTER_CONFIRM)이 있는 동일 근무지/날짜/근무유형 재신청 제한 검증용.
    // NOSHOW는 이 제한과 무관하므로 types로 명시적으로 필터링해서 제외한다.
    boolean existsByUserIdAndShift_WorkplaceIdAndShift_ShiftDateAndShift_ShiftTypeAndTypeIn(
            Long userId, Long workplaceId, LocalDate shiftDate, ShiftType shiftType, List<PenaltyType> types);
}
