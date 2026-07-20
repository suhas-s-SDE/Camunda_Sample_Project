package com.example.leave.dto;

/**
 * Body for completing a Manager/HR Approval User Task from our own REST API,
 * as an alternative to using the Tasklist UI.
 */
public record ApprovalDecisionDto(boolean approved, String comment) {
}
