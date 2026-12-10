package com.beautethatlasts.salon.repository;

import java.util.List;
import java.util.Optional;
import java.time.LocalDate;
import com.beautethatlasts.salon.model.AppointmentStatus;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import com.beautethatlasts.salon.model.Appointment;

public interface AppointmentRepository extends JpaRepository<Appointment, Long> {

    @EntityGraph(attributePaths = "customer")
    List<Appointment> findAllByOrderByAppointmentDateAscAppointmentTimeAsc();

    @EntityGraph(attributePaths = "customer")
    Optional<Appointment> findByReference(String reference);

    @EntityGraph(attributePaths = "customer")
    List<Appointment> findAllByCustomer_IdOrderByAppointmentDateDescAppointmentTimeDesc(Long customerId);

    @EntityGraph(attributePaths = "customer")
    List<Appointment> findAllByAppointmentDateAndStatusIn(LocalDate appointmentDate, java.util.Collection<AppointmentStatus> statuses);
}
