package com.example.leave.service;

import com.example.leave.domain.LeaveRequest;
import com.example.leave.domain.LeaveStatus;
import com.example.leave.dto.ApprovalDecisionDto;
import com.example.leave.dto.LeaveRequestDto;
import com.example.leave.repository.EmployeeRepository;
import com.example.leave.repository.LeaveRequestRepository;
import io.camunda.zeebe.client.ZeebeClient;
import io.camunda.zeebe.client.api.response.ProcessInstanceEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Map;

@Service
@RequiredArgsConstructor
public class LeaveRequestService {

    private final ZeebeClient zeebeClient;
    private final LeaveRequestRepository leaveRequestRepository;
    private final EmployeeRepository employeeRepository;

    /**
     * Persists the leave request and starts a new PROCESS INSTANCE of the
     * "leave-process" PROCESS DEFINITION, seeding it with the process
     * variables the BPMN gateways/workers rely on.
     */
    public LeaveRequest submitLeaveRequest(LeaveRequestDto dto) {
        String managerId = employeeRepository.findById(dto.employeeId())
                .map(employee -> employee.getManagerId())
                .orElseThrow(() -> new IllegalArgumentException("Unknown employee: " + dto.employeeId()));

        LeaveRequest entity = new LeaveRequest();
        entity.setEmployeeId(dto.employeeId());
        entity.setStartDate(dto.startDate());
        entity.setEndDate(dto.endDate());
        entity.setNumberOfDays(dto.numberOfDays());
        entity.setReason(dto.reason());
        entity.setStatus(LeaveStatus.SUBMITTED);
        leaveRequestRepository.save(entity);

        ProcessInstanceEvent instance = zeebeClient.newCreateInstanceCommand()
                .bpmnProcessId("leave-process")
                .latestVersion()
                .variables(Map.of(
                        "employeeId", dto.employeeId(),
                        "numberOfDays", dto.numberOfDays(),
                        "managerId", managerId
                ))
                .send()
                .join();

        entity.setProcessInstanceKey(String.valueOf(instance.getProcessInstanceKey()));
        return leaveRequestRepository.save(entity);
    }

    /**
     * Completes a User Task (Manager or HR Approval) given its userTaskKey -
     * an alternative entry point to using Tasklist's UI. The userTaskKey can
     * be found via Tasklist/Operate or Zeebe's user task search API.
     */
    public void completeApprovalTask(long userTaskKey, ApprovalDecisionDto decision) {
        zeebeClient.newUserTaskCompleteCommand(userTaskKey)
                .variables(Map.of(
                        "approved", decision.approved(),
                        "comment", decision.comment() == null ? "" : decision.comment()))
                .send()
                .join();
    }

    public LeaveRequest getLeaveRequest(Long id) {
        return leaveRequestRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Leave request not found: " + id));
    }
}
