# Employee Leave Management System - Camunda 8 Learning Project

A complete, runnable Spring Boot + Camunda 8 + H2 project built to teach Camunda 8
concepts hands-on: BPMN, Zeebe, Job Workers, User Tasks/Forms, Gateways, Timer &
Error Boundary Events, Business Errors, and testing.

## What's in here

- [`src/main/resources/bpmn/leave-process.bpmn`](src/main/resources/bpmn/leave-process.bpmn) - the executable process definition
- [`src/main/resources/forms/`](src/main/resources/forms) - Camunda Forms for the Manager/HR Approval user tasks
- [`src/main/java/com/example/leave/worker/`](src/main/java/com/example/leave/worker) - Job Workers implementing the Service Tasks
- [`src/main/java/com/example/leave/controller/LeaveRequestController.java`](src/main/java/com/example/leave/controller/LeaveRequestController.java) - REST API to submit requests and complete approval tasks
- [`src/test/java/com/example/leave/`](src/test/java/com/example/leave) - a worker unit test and a process test using an embedded Zeebe engine (no broker needed to run `mvn test`)

## The process (leave-process.bpmn)

```
Start -> Manager Approval (User Task, 3-day timeout)
           |-- rejected/timed out ---------------------------\
           +-- approved -> Days > 10? --No--> Validate Balance |
                              |                    |            |
                              Yes                  |(insufficient balance:
                              v                     |  BPMN error boundary)
                          HR Approval (User Task)   |            |
                              |-- rejected ----------|------------|
                              +-- approved --------> Validate Balance
                                                          |
                                                    (balance OK)
                                                          v
                                                     Approve Leave
                                                          v
                                                Notify Employee -> End (Approved)

  (any rejection/timeout/insufficient-balance path converges here)
                                                     Reject Leave
                                                          v
                                                Notify Employee -> End (Rejected)
```

Open the `.bpmn` file in [Camunda Modeler](https://camunda.com/download/modeler/) to see it rendered visually and to edit it.

## Prerequisites

- Java 21 (you already have this)
- Maven (if you don't have `mvn` on your PATH, IntelliJ IDEA ships one under
  `<IntelliJ install dir>/plugins/maven/lib/maven3/bin` - add that to PATH or run
  Maven goals from within IntelliJ)
- **Camunda 8 Run** - a local, no-Docker distribution of Zeebe + Operate + Tasklist.
  This is NOT Docker - it's a plain zip you unpack and run with a script, exactly
  like running a JAR.

### Installing Camunda 8 Run (one-time setup)

1. Go to the [Camunda 8 Run docs](https://docs.camunda.io/docs/self-managed/setup/deploy/local/c8run/)
   and download the distribution matching this project's Camunda version (`8.5.x` -
   see `<camunda.version>` in [pom.xml](pom.xml)).
2. Unzip it anywhere, e.g. `C:\camunda8run`.
3. From that folder, start it:
   - Newer versions: `c8run.exe start` (Windows)
   - Older versions: `start.bat` (Windows)
4. Wait until it logs that it's ready and opens Operate in your browser at
   `http://localhost:8080/operate`. Default login for all Camunda 8 Run UIs is
   **demo / demo**.
5. Leave this running in its own terminal window - this is your Zeebe engine,
   gRPC gateway (port `26500`), Operate, and Tasklist all in one.

You only need to do this once per machine; just re-run the start script whenever
you want to use Camunda again.

## Running the Spring Boot app

With Camunda 8 Run already started (step above):

```bash
mvn spring-boot:run
```

The app starts on **port 9090** (chosen deliberately to not collide with Camunda 8
Run's port 8080). On startup, it automatically deploys `leave-process.bpmn` and
both `.form` files to Zeebe (via the `@Deployment` annotation on
[`LeaveManagementApplication`](src/main/java/com/example/leave/LeaveManagementApplication.java)) -
watch the logs for a `DeploymentEvent` confirming this.

Sample employees/balances are seeded automatically from
[`data.sql`](src/main/resources/data.sql):

| Employee | Manager | Leave Balance |
|---|---|---|
| E1 (Alice) | M1 (Mona) | 20 days |
| E2 (Bob) | M1 (Mona) | 4 days |

## Walking through the happy path

**1. Submit a leave request** (as employee E1, 5 days - short enough to skip HR):

```bash
curl -X POST http://localhost:9090/api/leave-requests \
  -H "Content-Type: application/json" \
  -d '{"employeeId":"E1","startDate":"2026-08-01","endDate":"2026-08-05","numberOfDays":5,"reason":"Vacation"}'
```

Response includes the DB `id` and the Zeebe `processInstanceKey`. The process is
now sitting at the "Manager Approval" User Task.

**2. Find the pending task in Tasklist.** Open `http://localhost:8080/tasklist`,
log in as demo/demo, and you'll see "Manager Approval" waiting. Note its task key
(or just complete it from the UI directly with the form shown).

**3. Complete it via our own REST API instead** (grab the `userTaskKey` from
Tasklist's task list, or from Operate's instance view):

```bash
curl -X POST http://localhost:9090/api/leave-requests/user-tasks/<userTaskKey>/complete \
  -H "Content-Type: application/json" \
  -d '{"approved":true,"comment":"Enjoy your trip"}'
```

Since `numberOfDays <= 10`, the process skips HR and goes straight to balance
validation, deducts the days, and completes. Check the result:

```bash
curl http://localhost:9090/api/leave-requests/1
```

**4. Try the HR path:** submit a request for E1 with `numberOfDays: 15` (>10) -
after Manager Approval, it'll wait at "HR Approval" too, before validation.

**5. Try the business-error path:** submit a request for E2 (only 4 days balance)
asking for `numberOfDays: 10`. After manager approval, `Task_ValidateBalance`
throws a `ZeebeBpmnError`, caught by the `Boundary_InsufficientBalance` boundary
event, routing to rejection - **without creating an Operate incident**, since this
is an expected business outcome, not a bug. Compare this against what happens if
you break something unrelated (e.g. stop the app while a job is in flight) - that
shows up as a real Incident in Operate.

## Watching it live in Operate

Open `http://localhost:8080/operate`, find your process instance, and click into
it. You'll see the current token position highlighted directly on the BPMN
diagram, every process variable, and (if anything goes wrong unexpectedly) any
Incidents with a retry/resolve button.

## Running the tests

```bash
mvn test
```

- `ValidateLeaveBalanceWorkerTest` - pure unit test of the worker logic (mocked
  repository, no engine at all) - proves the business-error branch throws
  `ZeebeBpmnError` with the right error code.
- `LeaveProcessTest` - boots an embedded, in-memory Zeebe engine (via
  `zeebe-process-test-extension`), deploys the real BPMN + forms, starts an
  instance, and asserts it's correctly waiting at the Manager Approval task.
  No real Camunda 8 Run instance is needed for this - it's fully self-contained.

## Notes on version-pinning

This project deliberately pins `<camunda.version>` in `pom.xml` and the matching
`zeebe-process-test-extension` version together. The Spring Zeebe SDK
(`spring-boot-starter-camunda-sdk`) and the process-test library are developed in
different repos with slightly different release cadences, which can pull in
mismatched transitive versions of `camunda-xml-model` (you'd see a
`NoSuchMethodError` at runtime if this happens) - the `<dependencyManagement>`
block in `pom.xml` pins that dependency explicitly to avoid it. If you bump
`camunda.version`, re-run `mvn test` and check for this class of error.

## Where to go next

- Add a `hrReviewers` list + multi-instance HR approval (see the "Multi-Instance
  Activities" section of the accompanying learning guide).
- Add a Call Activity that extracts "Validate Leave Balance" into its own
  reusable process, callable from a second "Sabbatical Request" process.
- Wire up real email sending in `NotifyEmployeeWorker` instead of just logging.
