package com.beautethatlasts.salon.model;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

@Entity
@Table(name = "service_records")
public class ServiceRecord {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "appointment_id", nullable = false, unique = true)
    private Appointment appointment;

    @Column(nullable = false, length = 3000)
    private String notes;

    @Column(nullable = false)
    private LocalDateTime updatedAt;

    protected ServiceRecord() {
    }

    public ServiceRecord(Appointment appointment, String notes) {
        this.appointment = appointment;
        this.notes = notes;
    }

    @PrePersist
    @PreUpdate
    void updateTimestamp() {
        updatedAt = LocalDateTime.now();
    }

    public void updateNotes(String notes) {
        this.notes = notes;
    }

    public Long getId() { return id; }
    public Appointment getAppointment() { return appointment; }
    public String getNotes() { return notes; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
}
