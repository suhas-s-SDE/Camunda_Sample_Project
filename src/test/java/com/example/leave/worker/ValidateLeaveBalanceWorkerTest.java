package com.example.leave.worker;

import com.example.leave.domain.LeaveBalance;
import com.example.leave.repository.LeaveBalanceRepository;
import io.camunda.zeebe.client.api.response.ActivatedJob;
import io.camunda.zeebe.spring.client.exception.ZeebeBpmnError;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

/**
 * Unit test for the job worker - no Zeebe engine needed at all, since a
 * @JobWorker method is just a plain Java method taking an ActivatedJob.
 */
@ExtendWith(MockitoExtension.class)
class ValidateLeaveBalanceWorkerTest {

    @Mock
    private LeaveBalanceRepository leaveBalanceRepository;

    @Mock
    private ActivatedJob job;

    @Test
    void completesSuccessfullyWhenBalanceIsSufficient() {
        when(job.getVariablesAsMap()).thenReturn(Map.of("employeeId", "E1", "numberOfDays", 5));
        when(leaveBalanceRepository.findByEmployeeId("E1"))
                .thenReturn(Optional.of(new LeaveBalance(1L, "E1", 20)));

        ValidateLeaveBalanceWorker worker = new ValidateLeaveBalanceWorker(leaveBalanceRepository);

        Map<String, Object> result = worker.validateBalance(job);

        assertThat(result).containsEntry("balanceSufficient", true);
    }

    @Test
    void throwsBusinessErrorWhenBalanceIsInsufficient() {
        when(job.getVariablesAsMap()).thenReturn(Map.of("employeeId", "E2", "numberOfDays", 10));
        when(leaveBalanceRepository.findByEmployeeId("E2"))
                .thenReturn(Optional.of(new LeaveBalance(2L, "E2", 4)));

        ValidateLeaveBalanceWorker worker = new ValidateLeaveBalanceWorker(leaveBalanceRepository);

        assertThatThrownBy(() -> worker.validateBalance(job))
                .isInstanceOf(ZeebeBpmnError.class)
                .extracting(ex -> ((ZeebeBpmnError) ex).getErrorCode())
                .isEqualTo("INSUFFICIENT_BALANCE");
    }
}
