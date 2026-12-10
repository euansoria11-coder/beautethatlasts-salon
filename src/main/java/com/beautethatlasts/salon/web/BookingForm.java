package com.beautethatlasts.salon.web;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.Pattern;
import java.time.LocalDate;
import java.time.LocalTime;

import org.springframework.format.annotation.DateTimeFormat;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public class BookingForm {

    @NotBlank(message = "Full name is required.")
    @Size(max = 120, message = "Full name must be 120 characters or fewer.")
    private String fullName;

    @NotBlank(message = "Email address is required.")
    @Email
    @Size(max = 254, message = "Email address must be 254 characters or fewer.")
    private String email;

    @NotBlank(message = "Phone number is required.")
    @Size(max = 30, message = "Phone number must be 30 characters or fewer.")
    @Pattern(regexp = "^[+]?[0-9\\s()-]{7,30}$", message = "Enter a valid phone number (7 to 30 digits or symbols).")
    private String phone;

    @NotBlank(message = "Choose a valid salon service.")
    private String serviceCode;

    @NotNull(message = "Choose an appointment date.")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate appointmentDate;

    @NotNull(message = "Choose an appointment time.")
    @DateTimeFormat(iso = DateTimeFormat.ISO.TIME)
    private LocalTime appointmentTime;

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public String getServiceCode() {
        return serviceCode;
    }

    public void setServiceCode(String serviceCode) {
        this.serviceCode = serviceCode;
    }

    public LocalDate getAppointmentDate() {
        return appointmentDate;
    }

    public void setAppointmentDate(LocalDate appointmentDate) {
        this.appointmentDate = appointmentDate;
    }

    public LocalTime getAppointmentTime() {
        return appointmentTime;
    }

    public void setAppointmentTime(LocalTime appointmentTime) {
        this.appointmentTime = appointmentTime;
    }

    public boolean isComplete() {
        return hasText(fullName)
                && hasText(email)
                && hasText(phone)
                && hasText(serviceCode)
                && appointmentDate != null
                && appointmentTime != null;
    }

    public boolean hasSessionSelection() {
        return hasText(serviceCode) || appointmentDate != null || appointmentTime != null;
    }

    private static boolean hasText(String value) {
        return value != null && !value.isBlank();
    }
}
