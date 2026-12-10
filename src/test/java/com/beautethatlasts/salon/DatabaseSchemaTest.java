package com.beautethatlasts.salon;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import com.beautethatlasts.salon.model.AdminAccount;
import com.beautethatlasts.salon.model.Appointment;
import com.beautethatlasts.salon.model.AppointmentStatus;
import com.beautethatlasts.salon.model.Customer;
import com.beautethatlasts.salon.model.Feedback;
import com.beautethatlasts.salon.model.InventoryItem;
import com.beautethatlasts.salon.model.InventoryMovement;
import com.beautethatlasts.salon.model.InventoryMovementType;
import com.beautethatlasts.salon.model.Payment;
import com.beautethatlasts.salon.model.SalonService;
import com.beautethatlasts.salon.model.ServiceRecord;
import com.beautethatlasts.salon.model.StaffRequest;
import com.beautethatlasts.salon.model.StaffRequestStatus;
import com.beautethatlasts.salon.repository.ChangeAuditEventRepository;
import com.beautethatlasts.salon.repository.AdminAccountRepository;
import com.beautethatlasts.salon.repository.AppointmentRepository;
import com.beautethatlasts.salon.repository.CustomerRepository;
import com.beautethatlasts.salon.repository.FeedbackRepository;
import com.beautethatlasts.salon.repository.InventoryItemRepository;
import com.beautethatlasts.salon.repository.InventoryMovementRepository;
import com.beautethatlasts.salon.repository.PaymentRepository;
import com.beautethatlasts.salon.repository.SalonServiceRepository;
import com.beautethatlasts.salon.repository.ServiceRecordRepository;
import com.beautethatlasts.salon.repository.StaffRequestRepository;

@SpringBootTest
@Transactional
class DatabaseSchemaTest {

    @Autowired
    private AdminAccountRepository adminAccountRepository;

    @Autowired
    private AppointmentRepository appointmentRepository;

    @Autowired
    private CustomerRepository customerRepository;

    @Autowired
    private InventoryItemRepository inventoryItemRepository;

    @Autowired
    private PaymentRepository paymentRepository;

    @Autowired
    private SalonServiceRepository salonServiceRepository;

    @Autowired
    private StaffRequestRepository staffRequestRepository;

    @Autowired
    private FeedbackRepository feedbackRepository;

    @Autowired
    private ServiceRecordRepository serviceRecordRepository;

    @Autowired
    private InventoryMovementRepository inventoryMovementRepository;

    @Autowired
    private ChangeAuditEventRepository auditEventRepository;

    @Autowired
    private com.beautethatlasts.salon.service.SalonOperationsService salonOperationsService;

    @Test
    void persistsRecordsForAllDatabaseAreas() {
        adminAccountRepository.save(new AdminAccount("manager", "encoded-hash", "Salon Manager"));
        salonServiceRepository.save(new SalonService(
                "TEST_CUT", "Signature Cut", new BigDecimal("850.00"), "Cut and style", 75));
        inventoryItemRepository.save(new InventoryItem("SHAMPOO-01", "Salon Shampoo", "bottle", 12, 3));
        StaffRequest request = staffRequestRepository.save(new StaffRequest(
                "Sam Stylist", "sam@example.com", "Stylist", "+63 900 000 0000", "BTL-24", "Makati"));
        request.review(StaffRequestStatus.APPROVED);
        staffRequestRepository.save(request);
        feedbackRepository.save(new Feedback(null, null, 5, "Great service"));

        Customer customer = customerRepository.save(
                new Customer("Taylor Client", "taylor@example.com", "+63 917 555 0100"));
        Appointment appointment = appointmentRepository.save(new Appointment(
                customer, "Signature Cut", new BigDecimal("850.00"),
                LocalDate.now().plusDays(1), LocalTime.of(14, 30), 75));
        appointment.updateStatus(AppointmentStatus.CONFIRMED);
        appointment = appointmentRepository.save(appointment);
        serviceRecordRepository.save(new ServiceRecord(appointment, "Completed service notes"));
        inventoryMovementRepository.save(new InventoryMovement(
                inventoryItemRepository.findBySku("SHAMPOO-01").orElseThrow(),
                InventoryMovementType.RECEIVED, 12, "Opening stock", "manager"));

        paymentRepository.save(new Payment(appointment, new BigDecimal("850.00"), "PHP", "CASH"));
        auditEventRepository.save(new com.beautethatlasts.salon.model.ChangeAuditEvent(
                "manager", "ADMIN", "CREATE", "INVENTORY_ITEM", "1", null, "{\"quantityOnHand\":12}"));

        assertEquals(2, adminAccountRepository.count());
        assertEquals(4, salonServiceRepository.count());
        assertEquals(1, inventoryItemRepository.count());
        assertEquals(1, appointmentRepository.count());
        assertEquals(1, paymentRepository.count());
        assertEquals(1, staffRequestRepository.count());
        assertEquals(1, feedbackRepository.count());
        assertEquals(1, serviceRecordRepository.count());
        assertEquals(1, inventoryMovementRepository.count());
        assertEquals(1, auditEventRepository.count());
        assertEquals(AppointmentStatus.CONFIRMED, appointmentRepository.findById(appointment.getId())
                .orElseThrow().getStatus());
        assertNotNull(inventoryItemRepository.findBySku("SHAMPOO-01").orElseThrow().getUpdatedAt());
    }

    @Test
    void addingInventoryWithAnExistingSkuIncreasesExistingStock() {
        InventoryItem item = salonOperationsService.addInventoryItem(
                "EXISTING-SKU", "Existing shampoo", "bottle", 5, 2, "manager", "ADMIN");

        InventoryItem updated = salonOperationsService.addInventoryItem(
                "EXISTING-SKU", "Existing shampoo", "bottle", 1, 2, "manager", "ADMIN");

        assertEquals(1, inventoryItemRepository.count());
        assertEquals(item.getId(), updated.getId());
        assertEquals(6, updated.getQuantityOnHand());
    }

    @Test
    void recordsAdminMutationsAndInventoryMovementsWithHistory() {
        SalonService service = salonOperationsService.addService(
                "AUDIT_CUT", "Audit Test Cut", new BigDecimal("500.00"), "Test service", 45,
                "manager", "ADMIN");
        salonOperationsService.updateService(service.getId(), "Updated Test Cut",
                new BigDecimal("550.00"), "Updated description", 50, "manager", "ADMIN");

        InventoryItem item = salonOperationsService.addInventoryItem(
                "AUDIT-SKU", "Audit shampoo", "bottle", 5, 2, "manager", "ADMIN");
        salonOperationsService.adjustInventory(item.getId(), -2, "Used during appointment",
                "manager", "ADMIN");

        StaffRequest request = salonOperationsService.requestStaffAccess(
                "Casey Stylist", "casey@example.com", "Stylist", null, null, "Makati");
        salonOperationsService.reviewStaffRequest(
                request.getId(), StaffRequestStatus.APPROVED, "manager", "ADMIN");
        salonOperationsService.submitFeedback(null, null, 5, "Very happy");

        Customer customer = customerRepository.save(
                new Customer("Audit Customer", "audit@example.com", "+63 900 000 0001"));
        Appointment appointment = appointmentRepository.save(new Appointment(
                customer, "Updated Test Cut", new BigDecimal("550.00"),
                LocalDate.now().plusDays(1), LocalTime.of(15, 0), 60));
        salonOperationsService.updateAppointmentStatus(
                appointment.getId(), AppointmentStatus.CONFIRMED, "manager", "ADMIN");
        salonOperationsService.saveServiceRecord(
                appointment.getId(), "Color consultation completed", "manager", "ADMIN");
        salonOperationsService.recordPayment(
                appointment.getId(), new BigDecimal("550.00"), "PHP", "CASH", "manager", "ADMIN");

        assertEquals(2, inventoryMovementRepository
                .findAllByInventoryItemIdOrderByCreatedAtDesc(item.getId()).size());
        assertEquals(2, auditEventRepository
                .findAllByEntityTypeAndEntityIdOrderByOccurredAtDesc(
                        "SALON_SERVICE", service.getId().toString()).size());
        assertEquals(2, auditEventRepository
                .findAllByEntityTypeAndEntityIdOrderByOccurredAtDesc(
                        "INVENTORY_ITEM", item.getId().toString()).size());
        assertEquals(StaffRequestStatus.APPROVED,
                staffRequestRepository.findById(request.getId()).orElseThrow().getStatus());
        assertEquals(AppointmentStatus.CONFIRMED,
                appointmentRepository.findById(appointment.getId()).orElseThrow().getStatus());
        assertEquals(10, auditEventRepository.count());
    }
}
