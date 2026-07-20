package com.example.leave.domain;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class Employee {

    @Id
    private String id;

    private String name;
    private String email;

    /**
     * Id of this employee's manager. Used by the process to assign the
     * "Manager Approval" user task to the right person.
     */
    private String managerId;
}
