package com.example.leave.worker;

import io.camunda.zeebe.client.api.response.ActivatedJob;
import io.camunda.zeebe.spring.client.annotation.JobWorker;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * Service Task worker for "notify-employee". Used by BOTH the approved and
 * rejected branches of leave-process.bpmn (two BPMN tasks, one worker type) -
 * "notificationOutcome" is set per-branch via zeebe:input mapping in the BPMN.
 * In a real system this would send an email/Slack message; here we just log.
 */
@Slf4j
@Component
public class NotifyEmployeeWorker {

    @JobWorker(type = "notify-employee")
    public void notifyEmployee(final ActivatedJob job) {
        Map<String, Object> variables = job.getVariablesAsMap();
        String employeeId = (String) variables.get("employeeId");
        String outcome = (String) variables.get("notificationOutcome");

        log.info("Notifying employee {}: leave request {}", employeeId, outcome);
    }
}
