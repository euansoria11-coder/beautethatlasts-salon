package com.beautethatlasts.salon.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.beautethatlasts.salon.model.StaffRequest;
import com.beautethatlasts.salon.model.StaffRequestStatus;

public interface StaffRequestRepository extends JpaRepository<StaffRequest, Long> {

    List<StaffRequest> findAllByStatusOrderByCreatedAtAsc(StaffRequestStatus status);
}
