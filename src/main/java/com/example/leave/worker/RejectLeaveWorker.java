package com.example.leave.worker;

import com.example.leave.domain.LeaveStatus;
import com.example.leave.repository.LeaveRequestRepository;
import io.camunda.zeebe.client.api.response.ActivatedJob;
import io.camunda.zeebe.spring.client.annotation.JobWorker;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * Service Task worker for "reject-leave". Reached from manager rejection,
 * HR rejection, the manager-approval timeout, or an insufficient-balance
 * business error - all four paths converge here in the BPMN diagram.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class RejectLeaveWorker {

    private final LeaveRequestRepository leaveRequestRepository;

    @JobWorker(type = "reject-leave")
    public void rejectLeave(final ActivatedJob job) {
        String processInstanceKey = String.valueOf(job.getProcessInstanceKey());

        leaveRequestRepository.findByProcessInstanceKey(processInstanceKey)
                .ifPresent(request -> {
                    request.setStatus(LeaveStatus.REJECTED);
                    leaveRequestRepository.save(request);
                });

        log.info("Leave request rejected for process instance {}", processInstanceKey);
    }
}
