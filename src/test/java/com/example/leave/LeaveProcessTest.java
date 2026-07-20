package com.example.leave;

import io.camunda.zeebe.client.ZeebeClient;
import io.camunda.zeebe.client.api.response.ProcessInstanceEvent;
import io.camunda.zeebe.process.test.api.ZeebeTestEngine;
import io.camunda.zeebe.process.test.assertions.BpmnAssert;
import io.camunda.zeebe.process.test.extension.ZeebeProcessTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.Map;
import java.util.concurrent.TimeoutException;

/**
 * Integration test using the embedded Zeebe test engine (no real Zeebe
 * broker needed - the engine boots in-memory for the duration of the test).
 *
 * Demonstrates: deploying leave-process.bpmn, starting a process instance
 * with variables, and asserting it routes to and waits at the correct
 * User Task - i.e. that the Start Event -> Manager Approval wiring works.
 */
@ZeebeProcessTest
class LeaveProcessTest {

    // injected by the @ZeebeProcessTest extension
    private ZeebeTestEngine engine;
    private ZeebeClient client;

    @BeforeEach
    void deployProcess() throws InterruptedException, TimeoutException {
        client.newDeployResourceCommand()
                .addResourceFromClasspath("bpmn/leave-process.bpmn")
                .addResourceFromClasspath("forms/manager-approval-form.form")
                .addResourceFromClasspath("forms/hr-approval-form.form")
                .send()
                .join();
        engine.waitForIdleState(Duration.ofSeconds(1));
    }

    @Test
    void newLeaveRequestWaitsAtManagerApproval() throws InterruptedException, TimeoutException {
        ProcessInstanceEvent instance = client.newCreateInstanceCommand()
                .bpmnProcessId("leave-process")
                .latestVersion()
                .variables(Map.of("employeeId", "E1", "numberOfDays", 15, "managerId", "M1"))
                .send()
                .join();

        engine.waitForIdleState(Duration.ofSeconds(1));

        BpmnAssert.assertThat(instance)
                .isActive()
                .isWaitingAtElements("Task_ManagerApproval")
                .hasVariableWithValue("numberOfDays", 15)
                .hasVariableWithValue("managerId", "M1");
    }
}
