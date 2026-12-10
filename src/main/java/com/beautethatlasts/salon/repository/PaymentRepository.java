package com.beautethatlasts.salon.repository;

import java.util.List;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import com.beautethatlasts.salon.model.Payment;

public interface PaymentRepository extends JpaRepository<Payment, Long> {

    List<Payment> findAllByAppointmentIdOrderByCreatedAtDesc(Long appointmentId);

    @EntityGraph(attributePaths = {"appointment", "appointment.customer"})
    List<Payment> findAllByOrderByCreatedAtDesc();

    @EntityGraph(attributePaths = {"appointment", "appointment.customer"})
    List<Payment> findAllByAppointment_Customer_IdOrderByCreatedAtDesc(Long customerId);
}
