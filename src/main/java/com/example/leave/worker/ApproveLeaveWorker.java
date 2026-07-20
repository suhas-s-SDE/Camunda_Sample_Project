package com.example.leave.worker;

import com.example.leave.domain.LeaveBalance;
import com.example.leave.domain.LeaveRequest;
import com.example.leave.domain.LeaveStatus;
import com.example.leave.repository.LeaveBalanceRepository;
import com.example.leave.repository.LeaveRequestRepository;
import io.camunda.zeebe.client.api.response.ActivatedJob;
import io.camunda.zeebe.spring.client.annotation.JobWorker;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * Service Task worker for "approve-leave". Only reached once the balance has
 * been validated as sufficient - deducts the days and marks the request approved.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ApproveLeaveWorker {

    private final LeaveBalanceRepository leaveBalanceRepository;
    private final LeaveRequestRepository leaveRequestRepository;

    @JobWorker(type = "approve-leave")
    public void approveLeave(final ActivatedJob job) {
        Map<String, Object> variables = job.getVariablesAsMap();
        String employeeId = (String) variables.get("employeeId");
        int requestedDays = ((Number) variables.get("numberOfDays")).intValue();

        LeaveBalance balance = leaveBalanceRepository.findByEmployeeId(employeeId)
                .orElseThrow(() -> new IllegalStateException("No leave balance record found for employee " + employeeId));
        balance.setAvailableDays(balance.getAvailableDays() - requestedDays);
        leaveBalanceRepository.save(balance);

        leaveRequestRepository.findByProcessInstanceKey(String.valueOf(job.getProcessInstanceKey()))
                .ifPresent(request -> {
                    request.setStatus(LeaveStatus.APPROVED);
                    leaveRequestRepository.save(request);
                });

        log.info("Leave approved for employee {}: {} days deducted, {} remaining",
                employeeId, requestedDays, balance.getAvailableDays());
    }
}
