package com.beautethatlasts.salon.service;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.beautethatlasts.salon.model.Appointment;
import com.beautethatlasts.salon.model.AppointmentStatus;
import com.beautethatlasts.salon.model.Feedback;
import com.beautethatlasts.salon.model.InventoryItem;
import com.beautethatlasts.salon.model.InventoryMovement;
import com.beautethatlasts.salon.model.InventoryMovementType;
import com.beautethatlasts.salon.model.Payment;
import com.beautethatlasts.salon.model.PaymentStatus;
import com.beautethatlasts.salon.model.SalonService;
import com.beautethatlasts.salon.model.ServiceRecord;
import com.beautethatlasts.salon.model.StaffRequest;
import com.beautethatlasts.salon.model.StaffRequestStatus;
import com.beautethatlasts.salon.repository.AppointmentRepository;
import com.beautethatlasts.salon.repository.FeedbackRepository;
import com.beautethatlasts.salon.repository.InventoryItemRepository;
import com.beautethatlasts.salon.repository.InventoryMovementRepository;
import com.beautethatlasts.salon.repository.PaymentRepository;
import com.beautethatlasts.salon.repository.SalonServiceRepository;
import com.beautethatlasts.salon.repository.ServiceRecordRepository;
import com.beautethatlasts.salon.repository.StaffRequestRepository;

@Service
public class SalonOperationsService {

    private final AppointmentRepository appointmentRepository;
    private final FeedbackRepository feedbackRepository;
    private final InventoryItemRepository inventoryRepository;
    private final InventoryMovementRepository inventoryMovementRepository;
    private final PaymentRepository paymentRepository;
    private final SalonServiceRepository serviceRepository;
    private final ServiceRecordRepository serviceRecordRepository;
    private final StaffRequestRepository staffRequestRepository;
    private final AuditTrailService auditTrail;

    public SalonOperationsService(
            AppointmentRepository appointmentRepository,
            FeedbackRepository feedbackRepository,
            InventoryItemRepository inventoryRepository,
            InventoryMovementRepository inventoryMovementRepository,
            PaymentRepository paymentRepository,
            SalonServiceRepository serviceRepository,
            ServiceRecordRepository serviceRecordRepository,
            StaffRequestRepository staffRequestRepository,
            AuditTrailService auditTrail) {
        this.appointmentRepository = appointmentRepository;
        this.feedbackRepository = feedbackRepository;
        this.inventoryRepository = inventoryRepository;
        this.inventoryMovementRepository = inventoryMovementRepository;
        this.paymentRepository = paymentRepository;
        this.serviceRepository = serviceRepository;
        this.serviceRecordRepository = serviceRecordRepository;
        this.staffRequestRepository = staffRequestRepository;
        this.auditTrail = auditTrail;
    }

    @Transactional(readOnly = true)
    public List<SalonService> getServices() {
        return serviceRepository.findAllByActiveTrueOrderByNameAsc();
    }

    @Transactional
    public SalonService addService(String code, String name, BigDecimal price, String description,
            int durationMinutes, String actor, String actorType) {
        validateActor(actor, actorType);
        validateService(name, price, description, durationMinutes);
        if (code == null || code.isBlank() || code.trim().length() > 40
                || serviceRepository.existsByCode(code.trim())) {
            throw new IllegalArgumentException("Service code is required and must be unique.");
        }
        SalonService saved = serviceRepository.save(
                new SalonService(code.trim(), name.trim(), price, description.trim(), durationMinutes));
        auditTrail.record(actor, actorType, "CREATE", "SALON_SERVICE", saved.getId(), null,
                serviceState(saved));
        return saved;
    }

    @Transactional
    public SalonService updateService(Long id, String name, BigDecimal price, String description,
            int durationMinutes, String actor, String actorType) {
        validateActor(actor, actorType);
        validateService(name, price, description, durationMinutes);
        SalonService service = serviceRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Service not found."));
        Map<String, ?> before = serviceState(service);
        service.updateDetails(name.trim(), price, description.trim(), durationMinutes);
        SalonService saved = serviceRepository.save(service);
        auditTrail.record(actor, actorType, "UPDATE", "SALON_SERVICE", saved.getId(), before,
                serviceState(saved));
        return saved;
    }

    @Transactional
    public void archiveService(Long id, String actor, String actorType) {
        validateActor(actor, actorType);
        SalonService service = serviceRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Service not found."));
        Map<String, ?> before = serviceState(service);
        service.archive();
        serviceRepository.save(service);
        auditTrail.record(actor, actorType, "ARCHIVE", "SALON_SERVICE", id, before,
                serviceState(service));
    }

    @Transactional(readOnly = true)
    public List<InventoryItem> getInventory() {
        return inventoryRepository.findAll();
    }

    @Transactional
    public InventoryItem addInventoryItem(String sku, String name, String unit,
            int startingQuantity, int reorderLevel, String actor, String actorType) {
        validateActor(actor, actorType);
        if (sku == null || sku.isBlank() || sku.trim().length() > 80
                || name == null || name.isBlank() || name.trim().length() > 120
                || unit == null || unit.isBlank() || unit.trim().length() > 30
                || startingQuantity < 0 || reorderLevel < 0) {
            throw new IllegalArgumentException("Enter valid inventory item details.");
        }
        java.util.Optional<InventoryItem> existingItem = inventoryRepository.findBySku(sku.trim());
        if (existingItem.isPresent()) {
            InventoryItem item = existingItem.get();
            Map<String, ?> before = inventoryState(item);
            item.updateDetails(name.trim(), unit.trim(), reorderLevel);
            if (startingQuantity > 0) {
                item.adjustQuantity(startingQuantity);
                inventoryMovementRepository.save(new InventoryMovement(item,
                        InventoryMovementType.RECEIVED, startingQuantity,
                        "Stock added through inventory form", actor));
            }
            InventoryItem saved = inventoryRepository.save(item);
            auditTrail.record(actor, actorType, "ADJUST_STOCK", "INVENTORY_ITEM", saved.getId(),
                    before, inventoryState(saved));
            return saved;
        }
        InventoryItem item = inventoryRepository.save(new InventoryItem(
                sku.trim(), name.trim(), unit.trim(), 0, reorderLevel));
        if (startingQuantity > 0) {
            item.adjustQuantity(startingQuantity);
            inventoryMovementRepository.save(new InventoryMovement(item, InventoryMovementType.RECEIVED,
                    startingQuantity, "Opening stock", actor));
        }
        InventoryItem saved = inventoryRepository.save(item);
        auditTrail.record(actor, actorType, "CREATE", "INVENTORY_ITEM", saved.getId(), null,
                inventoryState(saved));
        return saved;
    }

    @Transactional
    public InventoryItem updateInventoryItem(Long id, String name, String unit, int reorderLevel,
            String actor, String actorType) {
        validateActor(actor, actorType);
        if (name == null || name.isBlank() || name.trim().length() > 120
                || unit == null || unit.isBlank() || unit.trim().length() > 30 || reorderLevel < 0) {
            throw new IllegalArgumentException("Enter valid inventory item details.");
        }
        InventoryItem item = inventoryRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Inventory item not found."));
        Map<String, ?> before = inventoryState(item);
        item.updateDetails(name.trim(), unit.trim(), reorderLevel);
        InventoryItem saved = inventoryRepository.save(item);
        auditTrail.record(actor, actorType, "UPDATE", "INVENTORY_ITEM", saved.getId(), before,
                inventoryState(saved));
        return saved;
    }

    @Transactional
    public InventoryItem adjustInventory(Long id, int delta, String reason, String actor, String actorType) {
        validateActor(actor, actorType);
        if (delta == 0 || reason == null || reason.isBlank() || reason.trim().length() > 500) {
            throw new IllegalArgumentException("A non-zero quantity change and reason are required.");
        }
        InventoryItem item = inventoryRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Inventory item not found."));
        Map<String, ?> before = inventoryState(item);
        item.adjustQuantity(delta);
        InventoryMovementType type = delta > 0 ? InventoryMovementType.RECEIVED : InventoryMovementType.USED;
        inventoryMovementRepository.save(new InventoryMovement(item, type, delta, reason.trim(), actor));
        InventoryItem saved = inventoryRepository.save(item);
        auditTrail.record(actor, actorType, "ADJUST_STOCK", "INVENTORY_ITEM", saved.getId(), before,
                inventoryState(saved));
        return saved;
    }

    @Transactional
    public StaffRequest requestStaffAccess(String fullName, String email, String requestedRole,
            String phone, String employeeId, String branch) {
        if (fullName == null || fullName.isBlank() || fullName.trim().length() > 120
                || email == null || !email.trim().matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")
                || email.trim().length() > 254 || requestedRole == null || requestedRole.isBlank()
                || (phone != null && phone.length() > 40)
                || (employeeId != null && employeeId.length() > 40)
                || (branch != null && branch.length() > 80)) {
            throw new IllegalArgumentException("Name, email, and requested role are required.");
        }
        String normalizedRole = requestedRole.trim().toUpperCase(java.util.Locale.ROOT);
        if (!java.util.Set.of("STYLIST", "FRONT DESK", "STAFF")
                .contains(normalizedRole)) {
            throw new IllegalArgumentException("Choose a valid staff role.");
        }
        StaffRequest saved = staffRequestRepository.save(new StaffRequest(
                fullName.trim(), email.trim().toLowerCase(java.util.Locale.ROOT),
                normalizedRole, phone == null ? null : phone.trim(),
                employeeId == null ? null : employeeId.trim(), branch == null ? null : branch.trim()));
        auditTrail.record("guest", "GUEST", "CREATE", "STAFF_REQUEST", saved.getId(), null,
                staffRequestState(saved));
        return saved;
    }

    @Transactional
    public StaffRequest reviewStaffRequest(Long id, StaffRequestStatus status, String actor, String actorType) {
        validateActor(actor, actorType);
        if (status == null || status == StaffRequestStatus.PENDING) {
            throw new IllegalArgumentException("Choose approved or rejected.");
        }
        StaffRequest request = staffRequestRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Staff request not found."));
        Map<String, ?> before = staffRequestState(request);
        request.review(status);
        StaffRequest saved = staffRequestRepository.save(request);
        auditTrail.record(actor, actorType, "REVIEW", "STAFF_REQUEST", saved.getId(), before,
                staffRequestState(saved));
        return saved;
    }

    @Transactional
    public Feedback submitFeedback(String customerName, String email, int rating, String comment) {
        if (rating < 1 || rating > 5 || comment == null || comment.isBlank() || comment.trim().length() > 2000
                || (customerName != null && customerName.length() > 120)
                || (email != null && !email.isBlank() && !email.trim().matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$"))) {
            throw new IllegalArgumentException("Enter a valid name, email, rating from 1 to 5, and comment (up to 2,000 characters).");
        }
        Feedback saved = feedbackRepository.save(new Feedback(customerName, email, rating, comment.trim()));
        auditTrail.record("guest", "GUEST", "CREATE", "FEEDBACK", saved.getId(), null,
                Map.of("rating", saved.getRating(), "comment", saved.getComment()));
        return saved;
    }

    @Transactional
    public ServiceRecord saveServiceRecord(Long appointmentId, String notes, String actor, String actorType) {
        validateActor(actor, actorType);
        if (notes == null || notes.isBlank() || notes.trim().length() > 3000) {
            throw new IllegalArgumentException("Service notes are required.");
        }
        Appointment appointment = appointmentRepository.findById(appointmentId)
                .orElseThrow(() -> new IllegalArgumentException("Appointment not found."));
        ServiceRecord record = serviceRecordRepository.findByAppointmentId(appointmentId).orElse(null);
        Map<String, ?> before = record == null ? null : Map.of("notes", record.getNotes());
        ServiceRecord savedRecord;
        if (record == null) {
            savedRecord = new ServiceRecord(appointment, notes.trim());
        } else {
            record.updateNotes(notes.trim());
            savedRecord = record;
        }
        ServiceRecord saved = serviceRecordRepository.save(savedRecord);
        auditTrail.record(actor, actorType, before == null ? "CREATE" : "UPDATE", "SERVICE_RECORD",
                saved.getId(), before, Map.of("appointmentId", appointmentId, "notes", saved.getNotes()));
        return saved;
    }

    @Transactional
    public Payment recordPayment(Long appointmentId, BigDecimal amount, String currency,
            String paymentMethod, String actor, String actorType) {
        validateActor(actor, actorType);
        if (amount == null || amount.signum() <= 0 || amount.scale() > 2 || amount.precision() > 10
                || currency == null || currency.isBlank() || paymentMethod == null || paymentMethod.isBlank()) {
            throw new IllegalArgumentException("Enter a valid payment amount, currency, and method.");
        }
        Appointment appointment = appointmentRepository.findById(appointmentId)
                .orElseThrow(() -> new IllegalArgumentException("Appointment not found."));
        if (appointment.getStatus() == AppointmentStatus.CANCELLED) {
            throw new IllegalArgumentException("Cancelled appointments cannot be paid.");
        }
        BigDecimal alreadyReserved = sumActivePayments(
                paymentRepository.findAllByAppointmentIdOrderByCreatedAtDesc(appointmentId), null);
        BigDecimal appointmentPrice = appointment.getPrice();
        if (appointmentPrice == null) {
            throw new IllegalArgumentException("Appointment price is required.");
        }
        BigDecimal remaining = appointmentPrice.subtract(alreadyReserved);
        if (amount.compareTo(remaining) > 0) {
            throw new IllegalArgumentException("Payment exceeds the remaining appointment balance of " + remaining + ".");
        }
        String normalizedMethod = paymentMethod.trim().toUpperCase(java.util.Locale.ROOT);
        if (!java.util.Set.of("CASH", "GCASH", "CARD", "BANK_TRANSFER").contains(normalizedMethod)) {
            throw new IllegalArgumentException("Choose a supported payment method.");
        }
        String normalizedCurrency = currency.trim().toUpperCase(java.util.Locale.ROOT);
        if (!normalizedCurrency.matches("[A-Z]{3}")) {
            throw new IllegalArgumentException("Enter a valid three-letter currency code.");
        }
        Payment payment = paymentRepository.save(new Payment(
                appointment, amount, normalizedCurrency, normalizedMethod));
        auditTrail.record(actor, actorType, "CREATE", "PAYMENT", payment.getId(), null,
                paymentState(payment));
        return payment;
    }

    @Transactional
    public Payment updatePaymentStatus(Long id, PaymentStatus status, String providerReference,
            String actor, String actorType) {
        validateActor(actor, actorType);
        if (status == null) {
            throw new IllegalArgumentException("Payment status is required.");
        }
        Payment payment = paymentRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Payment not found."));
        Map<String, ?> before = paymentState(payment);
        if (status == PaymentStatus.PAID || status == PaymentStatus.PENDING) {
            BigDecimal otherActive = sumActivePayments(
                    paymentRepository.findAllByAppointmentIdOrderByCreatedAtDesc(
                            payment.getAppointment().getId()),
                    payment.getId());
            BigDecimal paymentAmount = payment.getAmount();
            BigDecimal appointmentPrice = payment.getAppointment().getPrice();
            if (paymentAmount == null || appointmentPrice == null) {
                throw new IllegalArgumentException("Payment amount and appointment price are required.");
            }
            if (otherActive.add(paymentAmount).compareTo(appointmentPrice) > 0) {
                throw new IllegalArgumentException("This payment would exceed the remaining appointment balance.");
            }
        }
        payment.updateStatus(status, providerReference);
        Payment saved = paymentRepository.save(payment);
        auditTrail.record(actor, actorType, "UPDATE_STATUS", "PAYMENT", saved.getId(), before,
                paymentState(saved));
        return saved;
    }

    @Transactional
    public Appointment updateAppointmentStatus(Long id, AppointmentStatus status, String actor, String actorType) {
        validateActor(actor, actorType);
        if (status == null) {
            throw new IllegalArgumentException("Appointment status is required.");
        }
        Appointment appointment = appointmentRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Appointment not found."));
        String before = appointment.getStatus().name();
        appointment.updateStatus(status);
        Appointment saved = appointmentRepository.save(appointment);
        auditTrail.record(actor, actorType, "UPDATE_STATUS", "APPOINTMENT", saved.getId(),
                Map.of("status", before), Map.of("status", saved.getStatus().name()));
        return saved;
    }

    private void validateActor(String actor, String actorType) {
        if (actor == null || actor.isBlank() || actorType == null || actorType.isBlank()) {
            throw new IllegalArgumentException("Audit actor and actor type are required.");
        }
    }

    private void validateService(String name, BigDecimal price, String description, int durationMinutes) {
        if (name == null || name.isBlank() || name.trim().length() > 120
                || price == null || price.signum() <= 0 || price.scale() > 2 || price.precision() > 10
                || description == null || description.trim().length() > 500 || durationMinutes <= 0
                || durationMinutes > 1440) {
            throw new IllegalArgumentException("Enter valid service details.");
        }
    }

    private BigDecimal sumActivePayments(List<Payment> payments, Long excludedPaymentId) {
        BigDecimal total = BigDecimal.ZERO;
        for (Payment payment : payments) {
            if (excludedPaymentId != null && excludedPaymentId.equals(payment.getId())) {
                continue;
            }
            if (payment.getStatus() == PaymentStatus.PAID
                    || payment.getStatus() == PaymentStatus.PENDING) {
                BigDecimal amount = payment.getAmount();
                if (amount != null) {
                    total = total.add(amount);
                }
            }
        }
        return total;
    }

    private Map<String, ?> serviceState(SalonService service) {
        return Map.of("code", service.getCode(), "name", service.getName(), "price", service.getPrice(),
                "description", service.getDescription(), "durationMinutes", service.getDurationMinutes(),
                "active", service.isActive());
    }

    private Map<String, ?> inventoryState(InventoryItem item) {
        return Map.of("sku", item.getSku(), "name", item.getName(), "unit", item.getUnit(),
                "quantityOnHand", item.getQuantityOnHand(), "reorderLevel", item.getReorderLevel());
    }

    private Map<String, ?> staffRequestState(StaffRequest request) {
        return Map.of("fullName", request.getFullName(), "email", request.getEmail(),
                "requestedRole", request.getRequestedRole(), "status", request.getStatus().name());
    }

    private Map<String, ?> paymentState(Payment payment) {
        return Map.of("appointmentId", payment.getAppointment().getId(), "amount", payment.getAmount(),
                "currency", payment.getCurrency(), "paymentMethod", payment.getPaymentMethod(),
                "status", payment.getStatus().name());
    }
}
