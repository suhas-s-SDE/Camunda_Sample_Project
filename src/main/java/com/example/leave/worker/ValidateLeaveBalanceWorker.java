package com.example.leave.worker;

import com.example.leave.domain.LeaveBalance;
import com.example.leave.repository.LeaveBalanceRepository;
import io.camunda.zeebe.client.api.response.ActivatedJob;
import io.camunda.zeebe.spring.client.annotation.JobWorker;
import io.camunda.zeebe.spring.client.exception.ZeebeBpmnError;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * Service Task worker for "validate-balance".
 *
 * Demonstrates a BUSINESS ERROR: if the employee doesn't have enough leave
 * days, we throw a {@link ZeebeBpmnError} instead of a generic
 * RuntimeException. This is caught by the error boundary event
 * "Boundary_InsufficientBalance" in leave-process.bpmn and routed to the
 * rejection path in the diagram - it is an expected, modeled outcome,
 * not an incident.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ValidateLeaveBalanceWorker {

    private static final String INSUFFICIENT_BALANCE_ERROR_CODE = "INSUFFICIENT_BALANCE";

    private final LeaveBalanceRepository leaveBalanceRepository;

    @JobWorker(type = "validate-balance")
    public Map<String, Object> validateBalance(final ActivatedJob job) {
        Map<String, Object> variables = job.getVariablesAsMap();
        String employeeId = (String) variables.get("employeeId");
        int requestedDays = ((Number) variables.get("numberOfDays")).intValue();

        log.info("Validating leave balance for employee {} requesting {} days", employeeId, requestedDays);

        LeaveBalance balance = leaveBalanceRepository.findByEmployeeId(employeeId)
                .orElseThrow(() -> new IllegalStateException("No leave balance record found for employee " + employeeId));

        if (balance.getAvailableDays() < requestedDays) {
            throw new ZeebeBpmnError(
                    INSUFFICIENT_BALANCE_ERROR_CODE,
                    "Employee " + employeeId + " has only " + balance.getAvailableDays()
                            + " day(s) available but requested " + requestedDays,
                    Map.of());
        }

        return Map.of("balanceSufficient", true);
    }
}
