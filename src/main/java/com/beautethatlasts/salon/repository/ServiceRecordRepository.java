package com.beautethatlasts.salon.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import com.beautethatlasts.salon.model.ServiceRecord;

public interface ServiceRecordRepository extends JpaRepository<ServiceRecord, Long> {

    Optional<ServiceRecord> findByAppointmentId(Long appointmentId);

    @EntityGraph(attributePaths = {"appointment", "appointment.customer"})
    List<ServiceRecord> findAllByOrderByUpdatedAtDesc();
}
