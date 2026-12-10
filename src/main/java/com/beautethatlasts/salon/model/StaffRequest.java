package com.beautethatlasts.salon.model;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

@Entity
@Table(name = "staff_requests")
public class StaffRequest {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 120)
    private String fullName;

    @Column(nullable = false, length = 254)
    private String email;

    @Column(nullable = false, length = 60)
    private String requestedRole;

    @Column(length = 40)
    private String phone;

    @Column(length = 40)
    private String employeeId;

    @Column(length = 80)
    private String branch;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private StaffRequestStatus status = StaffRequestStatus.PENDING;

    @Column(nullable = false)
    private LocalDateTime createdAt;

    @Column(nullable = false)
    private LocalDateTime updatedAt;

    protected StaffRequest() {
    }

    public StaffRequest(String fullName, String email, String requestedRole,
            String phone, String employeeId, String branch) {
        this.fullName = fullName;
        this.email = email;
        this.requestedRole = requestedRole;
        this.phone = phone;
        this.employeeId = employeeId;
        this.branch = branch;
    }

    @PrePersist
    void initializeTimestamps() {
        LocalDateTime now = LocalDateTime.now();
        createdAt = now;
        updatedAt = now;
    }

    @PreUpdate
    void updateTimestamp() {
        updatedAt = LocalDateTime.now();
    }

    public void review(StaffRequestStatus status) {
        this.status = status;
    }

    public Long getId() { return id; }
    public String getFullName() { return fullName; }
    public String getEmail() { return email; }
    public String getRequestedRole() { return requestedRole; }
    public String getPhone() { return phone; }
    public String getEmployeeId() { return employeeId; }
    public String getBranch() { return branch; }
    public StaffRequestStatus getStatus() { return status; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
}
