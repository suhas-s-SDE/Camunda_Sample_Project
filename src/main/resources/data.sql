-- Sample employees. E1 and E2 report to M1. HR-relevant requests (>10 days) route to H1.
MERGE INTO employee (id, name, email, manager_id) VALUES ('E1', 'Alice Employee', 'alice@example.com', 'M1');
MERGE INTO employee (id, name, email, manager_id) VALUES ('E2', 'Bob Employee', 'bob@example.com', 'M1');
MERGE INTO employee (id, name, email, manager_id) VALUES ('M1', 'Mona Manager', 'mona@example.com', NULL);
MERGE INTO employee (id, name, email, manager_id) VALUES ('H1', 'Harry HR', 'harry@example.com', NULL);

DELETE FROM leave_balance WHERE employee_id IN ('E1', 'E2');
INSERT INTO leave_balance (employee_id, available_days) VALUES ('E1', 20);
INSERT INTO leave_balance (employee_id, available_days) VALUES ('E2', 4);
