package com.example.leave.repository;

import com.example.leave.domain.LeaveRequest;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface LeaveRequestRepository extends JpaRepository<LeaveRequest, Long> {
    Optional<LeaveRequest> findByProcessInstanceKey(String processInstanceKey);
}
