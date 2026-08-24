package com.shiftflow.shift.service;

import java.time.LocalDate;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.shiftflow.global.exception.DuplicateResourceException;
import com.shiftflow.global.exception.ResourceNotFoundException;
import com.shiftflow.shift.dto.ShiftCreateRequest;
import com.shiftflow.shift.dto.ShiftResponse;
import com.shiftflow.shift.entity.Shift;
import com.shiftflow.shift.repository.ShiftRepository;
import com.shiftflow.workplace.entity.Workplace;
import com.shiftflow.workplace.service.WorkplaceService;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class ShiftService {

    private final ShiftRepository shiftRepository;
    private final WorkplaceService workplaceService;

    @Transactional
    public ShiftResponse createShift(ShiftCreateRequest request) {
        Workplace workplace = workplaceService.getWorkplaceEntity(request.workplaceId());

        // TODO: 시간대가 부분적으로 겹치는 경우까지 막으려면 QueryDSL로 겹침 판정 쿼리가 필요함 - 추후 고도화 예정
        boolean isDuplicate = shiftRepository.existsByWorkplaceIdAndShiftDateAndStartTimeAndEndTime(
                request.workplaceId(), request.shiftDate(), request.startTime(), request.endTime());

        if (isDuplicate) {
            throw new DuplicateResourceException("동일한 조건의 근무가 이미 등록되어 있습니다.");
        }

        Shift shift = request.toEntity(workplace);

        return ShiftResponse.from(shiftRepository.save(shift));
    }

    @Transactional(readOnly = true)
    public List<ShiftResponse> getShifts(LocalDate date, Long workplaceId) {
        List<Shift> shifts;

        if (date != null && workplaceId != null) {
            shifts = shiftRepository.findAllByShiftDateAndWorkplaceId(date, workplaceId);
        } else if (date != null) {
            shifts = shiftRepository.findAllByShiftDate(date);
        } else if (workplaceId != null) {
            shifts = shiftRepository.findAllByWorkplaceId(workplaceId);
        } else {
            shifts = shiftRepository.findAll();
        }

        return shifts.stream()
                .map(ShiftResponse::from)
                .toList();
    }

    // Shift Entity를 그대로 반환하는 내부용 메서드 (다른 도메인 서비스에서 사용)
    @Transactional(readOnly = true)
    public Shift getShiftEntity(Long shiftId) {
        return shiftRepository.findById(shiftId)
                .orElseThrow(() -> new ResourceNotFoundException("존재하지 않는 근무입니다."));
    }
}
