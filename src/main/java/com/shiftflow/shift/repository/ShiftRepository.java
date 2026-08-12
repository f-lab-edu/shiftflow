package com.shiftflow.shift.repository;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.shiftflow.shift.entity.Shift;

public interface ShiftRepository extends JpaRepository<Shift, Long> {

    boolean existsByWorkplaceIdAndShiftDateAndStartTimeAndEndTime(
            Long workplaceId, LocalDate shiftDate, LocalTime startTime, LocalTime endTime);

    List<Shift> findAllByShiftDate(LocalDate shiftDate);

    List<Shift> findAllByWorkplaceId(Long workplaceId);

    List<Shift> findAllByShiftDateAndWorkplaceId(LocalDate shiftDate, Long workplaceId);
}
