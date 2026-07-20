package com.example.leave.dto;

import com.example.leave.domain.LeaveRequest;
import com.example.leave.domain.LeaveStatus;

import java.time.LocalDate;

public record LeaveRequestResponseDto(
        Long id,
        String employeeId,
        LocalDate startDate,
        LocalDate endDate,
        int numberOfDays,
        LeaveStatus status,
        String processInstanceKey
) {
    public static LeaveRequestResponseDto from(LeaveRequest entity) {
        return new LeaveRequestResponseDto(
                entity.getId(),
                entity.getEmployeeId(),
                entity.getStartDate(),
                entity.getEndDate(),
                entity.getNumberOfDays(),
                entity.getStatus(),
                entity.getProcessInstanceKey());
    }
}
