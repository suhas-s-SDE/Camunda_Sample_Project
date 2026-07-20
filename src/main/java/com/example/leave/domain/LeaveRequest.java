package com.example.leave.domain;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;

@Entity
@Getter
@Setter
@NoArgsConstructor
public class LeaveRequest {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String employeeId;
    private LocalDate startDate;
    private LocalDate endDate;
    private int numberOfDays;
    private String reason;

    @Enumerated(EnumType.STRING)
    private LeaveStatus status;

    /**
     * Links this JPA row to the running Zeebe process instance so we can
     * look up "where is this request right now" (e.g. via Operate) and so
     * REST endpoints can complete the right user task for it.
     */
    private String processInstanceKey;

    private String managerComment;
    private String hrComment;
}
