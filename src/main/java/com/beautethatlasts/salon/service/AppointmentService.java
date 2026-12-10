package com.beautethatlasts.salon.service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.beautethatlasts.salon.model.Appointment;
import com.beautethatlasts.salon.model.Customer;
import com.beautethatlasts.salon.repository.AppointmentRepository;
import com.beautethatlasts.salon.repository.CustomerRepository;
import com.beautethatlasts.salon.repository.SalonServiceRepository;
import com.beautethatlasts.salon.web.BookingForm;

@Service
public class AppointmentService {

    private final CustomerRepository customerRepository;
    private final AppointmentRepository appointmentRepository;
    private final SalonServiceRepository serviceRepository;
    private final AuditTrailService auditTrail;

    public AppointmentService(CustomerRepository customerRepository, AppointmentRepository appointmentRepository,
            SalonServiceRepository serviceRepository, AuditTrailService auditTrail) {
        this.customerRepository = customerRepository;
        this.appointmentRepository = appointmentRepository;
        this.serviceRepository = serviceRepository;
        this.auditTrail = auditTrail;
    }

    @Transactional(readOnly = true)
    public List<ServiceOption> getServices() {
        return serviceRepository.findAllByActiveTrueOrderByNameAsc().stream()
                .map(AppointmentService::toOption)
                .toList();
    }

    @Transactional(readOnly = true)
    public Optional<ServiceOption> getService(String code) {
        return code == null ? Optional.empty()
                : serviceRepository.findByCodeAndActiveTrue(code).map(AppointmentService::toOption);
    }

    @Transactional
    public Appointment createBooking(BookingForm form, String customerEmail) {
        if (form == null || !form.isComplete()) {
            throw new IllegalArgumentException("Complete all booking details before confirming.");
        }
        if (form.getAppointmentDate().isBefore(LocalDate.now())) {
            throw new IllegalArgumentException("Choose today or a future appointment date.");
        }

        com.beautethatlasts.salon.model.SalonService service = serviceRepository
                .findByCodeAndActiveTrue(form.getServiceCode().trim())
                .orElseThrow(() -> new IllegalArgumentException("Choose a valid salon service."));

        if (customerEmail == null || customerEmail.isBlank()) {
            throw new IllegalArgumentException("Please sign in with a customer account before booking.");
        }
        Customer customer = customerRepository.findByEmail(
                customerEmail.trim().toLowerCase(java.util.Locale.ROOT))
                .filter(account -> account != null && account.isEnabled())
                .orElseThrow(() -> new IllegalArgumentException("Your customer account could not be verified. Please sign in again."));

        LocalDateTime requestedStart = LocalDateTime.of(form.getAppointmentDate(), form.getAppointmentTime());
        if (requestedStart.isBefore(LocalDateTime.now())) {
            throw new IllegalArgumentException("Choose an appointment time that has not passed.");
        }
        LocalDateTime requestedEnd = requestedStart.plusMinutes(service.getDurationMinutes());
        List<Appointment> sameDay = appointmentRepository.findAllByAppointmentDateAndStatusIn(
                form.getAppointmentDate(), java.util.List.of(
                        com.beautethatlasts.salon.model.AppointmentStatus.BOOKED,
                        com.beautethatlasts.salon.model.AppointmentStatus.CONFIRMED));
        boolean conflict = sameDay.stream().anyMatch(existing -> {
            LocalDateTime existingStart = LocalDateTime.of(existing.getAppointmentDate(), existing.getAppointmentTime());
            LocalDateTime existingEnd = existingStart.plusMinutes(existing.getDurationMinutes());
            return requestedStart.isBefore(existingEnd) && existingStart.isBefore(requestedEnd);
        });
        if (conflict) {
            throw new IllegalArgumentException("That time is already booked. Please choose another time.");
        }

        Appointment appointment = new Appointment(
                customer,
                service.getName(),
                service.getPrice(),
                form.getAppointmentDate(),
                form.getAppointmentTime(),
                service.getDurationMinutes());
        Appointment saved = appointmentRepository.save(appointment);
        auditTrail.record(customer.getEmail(), "CUSTOMER", "CREATE", "APPOINTMENT", saved.getId(), null,
                java.util.Map.of("reference", saved.getReference(), "status", saved.getStatus().name()));
        return saved;
    }

    @Transactional(readOnly = true)
    public List<Appointment> getAppointments() {
        return appointmentRepository.findAllByOrderByAppointmentDateAscAppointmentTimeAsc();
    }

    @Transactional(readOnly = true)
    public Optional<Appointment> findByReference(String reference) {
        return appointmentRepository.findByReference(reference);
    }

    private static ServiceOption toOption(com.beautethatlasts.salon.model.SalonService service) {
        return new ServiceOption(service.getCode(), service.getName(), service.getPrice(),
                service.getDescription());
    }

    public record ServiceOption(String code, String name, BigDecimal price, String description) {
    }
}
