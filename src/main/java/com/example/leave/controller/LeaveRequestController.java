package com.example.leave.controller;

import com.example.leave.domain.LeaveRequest;
import com.example.leave.dto.ApprovalDecisionDto;
import com.example.leave.dto.LeaveRequestDto;
import com.example.leave.dto.LeaveRequestResponseDto;
import com.example.leave.service.LeaveRequestService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/leave-requests")
@RequiredArgsConstructor
public class LeaveRequestController {

    private LeaveRequestService leaveRequestService;

    /**
     * Submits a new leave request. This starts a new Zeebe process instance
     * of "leave-process" and returns immediately - the request then sits at
     * the "Manager Approval" User Task until someone completes it.
     */
    @PostMapping
    public ResponseEntity<LeaveRequestResponseDto> submitLeaveRequest(@Valid @RequestBody LeaveRequestDto dto) {
        LeaveRequest created = leaveRequestService.submitLeaveRequest(dto);
        return ResponseEntity.status(HttpStatus.CREATED).body(LeaveRequestResponseDto.from(created));
    }

    @GetMapping("/{id}")
    public ResponseEntity<LeaveRequestResponseDto> getLeaveRequest(@PathVariable Long id) {
        return ResponseEntity.ok(LeaveRequestResponseDto.from(leaveRequestService.getLeaveRequest(id)));
    }

    /**
     * Completes the Manager or HR Approval User Task directly from our own
     * API (instead of using the Tasklist UI). The userTaskKey is visible in
     * Tasklist/Operate for the pending task.
     */
    @PostMapping("/user-tasks/{userTaskKey}/complete")
    public ResponseEntity<Void> completeApprovalTask(@PathVariable long userTaskKey,
                                                       @RequestBody ApprovalDecisionDto decision) {
        leaveRequestService.completeApprovalTask(userTaskKey, decision);
        return ResponseEntity.noContent().build();
    }
}
