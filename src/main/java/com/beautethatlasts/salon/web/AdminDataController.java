package com.beautethatlasts.salon.web;

import java.math.BigDecimal;
import java.util.List;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.beautethatlasts.salon.model.AppointmentStatus;
import com.beautethatlasts.salon.model.InventoryItem;
import com.beautethatlasts.salon.model.Payment;
import com.beautethatlasts.salon.model.PaymentStatus;
import com.beautethatlasts.salon.model.StaffRequestStatus;
import com.beautethatlasts.salon.repository.AppointmentRepository;
import com.beautethatlasts.salon.repository.ChangeAuditEventRepository;
import com.beautethatlasts.salon.repository.FeedbackRepository;
import com.beautethatlasts.salon.repository.InventoryMovementRepository;
import com.beautethatlasts.salon.repository.PaymentRepository;
import com.beautethatlasts.salon.repository.ServiceRecordRepository;
import com.beautethatlasts.salon.repository.StaffRequestRepository;
import com.beautethatlasts.salon.service.CurrentActorService;
import com.beautethatlasts.salon.service.SalonOperationsService;

@Controller
public class AdminDataController {

    private final SalonOperationsService operationsService;
    private final CurrentActorService currentActorService;
    private final AppointmentRepository appointmentRepository;
    private final ChangeAuditEventRepository auditRepository;
    private final FeedbackRepository feedbackRepository;
    private final InventoryMovementRepository inventoryMovementRepository;
    private final PaymentRepository paymentRepository;
    private final ServiceRecordRepository serviceRecordRepository;
    private final StaffRequestRepository staffRequestRepository;

    public AdminDataController(
            SalonOperationsService operationsService,
            CurrentActorService currentActorService,
            AppointmentRepository appointmentRepository,
            ChangeAuditEventRepository auditRepository,
            FeedbackRepository feedbackRepository,
            InventoryMovementRepository inventoryMovementRepository,
            PaymentRepository paymentRepository,
            ServiceRecordRepository serviceRecordRepository,
            StaffRequestRepository staffRequestRepository) {
        this.operationsService = operationsService;
        this.currentActorService = currentActorService;
        this.appointmentRepository = appointmentRepository;
        this.auditRepository = auditRepository;
        this.feedbackRepository = feedbackRepository;
        this.inventoryMovementRepository = inventoryMovementRepository;
        this.paymentRepository = paymentRepository;
        this.serviceRecordRepository = serviceRecordRepository;
        this.staffRequestRepository = staffRequestRepository;
    }

    @GetMapping("/admin/services")
    public String services(Model model) {
        model.addAttribute("services", operationsService.getServices());
        return "admin/services";
    }

    @PostMapping("/admin/services")
    public String addService(
            @RequestParam String code,
            @RequestParam String name,
            @RequestParam BigDecimal price,
            @RequestParam String description,
            @RequestParam int durationMinutes,
            RedirectAttributes redirectAttributes) {
        var actor = currentActorService.current();
        return runAndRedirect(() -> operationsService.addService(code, name, price, description,
                durationMinutes, actor.name(), actor.type()), "/admin/services", redirectAttributes);
    }

    @PostMapping("/admin/services/update")
    public String updateService(
            @RequestParam Long id,
            @RequestParam String name,
            @RequestParam BigDecimal price,
            @RequestParam String description,
            @RequestParam int durationMinutes,
            RedirectAttributes redirectAttributes) {
        var actor = currentActorService.current();
        return runAndRedirect(() -> operationsService.updateService(id, name, price, description,
                durationMinutes, actor.name(), actor.type()), "/admin/services", redirectAttributes);
    }

    @PostMapping("/admin/services/archive")
    public String archiveService(@RequestParam Long id, RedirectAttributes redirectAttributes) {
        var actor = currentActorService.current();
        return runAndRedirect(() -> operationsService.archiveService(id, actor.name(), actor.type()),
                "/admin/services", redirectAttributes);
    }

    @GetMapping("/admin/inventory")
    public String inventory(Model model) {
        model.addAttribute("items", operationsService.getInventory());
        model.addAttribute("movements", inventoryMovementRepository.findAllByOrderByCreatedAtDesc());
        return "admin/inventory";
    }

    @PostMapping("/admin/inventory")
    public String addInventoryItem(
            @RequestParam String sku,
            @RequestParam String name,
            @RequestParam String unit,
            @RequestParam int quantity,
            @RequestParam int reorderLevel,
            RedirectAttributes redirectAttributes) {
        var actor = currentActorService.current();
        return runAndRedirect(() -> operationsService.addInventoryItem(sku, name, unit, quantity,
                reorderLevel, actor.name(), actor.type()), "/admin/inventory", redirectAttributes);
    }

    @PostMapping("/admin/inventory/update")
    public String updateInventoryItem(
            @RequestParam Long id,
            @RequestParam String name,
            @RequestParam String unit,
            @RequestParam int reorderLevel,
            RedirectAttributes redirectAttributes) {
        var actor = currentActorService.current();
        return runAndRedirect(() -> operationsService.updateInventoryItem(id, name, unit,
                reorderLevel, actor.name(), actor.type()), "/admin/inventory", redirectAttributes);
    }

    
@PostMapping("/admin/inventory/receive")
public String receiveInventory(
        @RequestParam Long id,
        @RequestParam int quantity,
        @RequestParam String reason,
        RedirectAttributes redirectAttributes) {

    var actor = currentActorService.current();

    return runAndRedirect(
        () -> {
            if (quantity <= 0) {
                throw new IllegalArgumentException(
                    "Quantity must be greater than zero."
                );
            }

            operationsService.adjustInventory(
                id,
                quantity,
                reason,
                actor.name(),
                actor.type()
            );
        },
        "/admin/inventory",
        redirectAttributes
    );
}


    @PostMapping("/admin/appointments/status")
    public String updateAppointmentStatus(
            @RequestParam Long id,
            @RequestParam AppointmentStatus status,
            RedirectAttributes redirectAttributes) {
        var actor = currentActorService.current();
        return runAndRedirect(() -> operationsService.updateAppointmentStatus(
                id, status, actor.name(), actor.type()), "/admin/page4", redirectAttributes);
    }

    @GetMapping("/admin/staff-requests")
    public String staffRequests(Model model) {
        model.addAttribute("requests", staffRequestRepository.findAll());
        return "admin/staff-requests";
    }

    @PostMapping("/admin/staff-requests/review")
    public String reviewStaffRequest(
            @RequestParam Long id,
            @RequestParam StaffRequestStatus status,
            RedirectAttributes redirectAttributes) {
        var actor = currentActorService.current();
        return runAndRedirect(() -> operationsService.reviewStaffRequest(
                id, status, actor.name(), actor.type()), "/admin/staff-requests", redirectAttributes);
    }

    @GetMapping("/admin/payments")
    public String payments(Model model) {
        model.addAttribute("payments", paymentRepository.findAllByOrderByCreatedAtDesc());
        model.addAttribute("appointments", appointmentRepository.findAllByOrderByAppointmentDateAscAppointmentTimeAsc());
        model.addAttribute("statuses", PaymentStatus.values());
        return "admin/payments";
    }

    @PostMapping("/admin/payments")
    public String recordPayment(
            @RequestParam Long appointmentId,
            @RequestParam BigDecimal amount,
            @RequestParam String currency,
            @RequestParam String paymentMethod,
            RedirectAttributes redirectAttributes) {
        var actor = currentActorService.current();
        return runAndRedirect(() -> operationsService.recordPayment(appointmentId, amount,
                currency, paymentMethod, actor.name(), actor.type()), "/admin/payments", redirectAttributes);
    }

    @PostMapping("/admin/payments/status")
    public String updatePaymentStatus(
            @RequestParam Long id,
            @RequestParam PaymentStatus status,
            @RequestParam(required = false) String providerReference,
            RedirectAttributes redirectAttributes) {
        var actor = currentActorService.current();
        return runAndRedirect(() -> operationsService.updatePaymentStatus(
                id, status, providerReference, actor.name(), actor.type()), "/admin/payments", redirectAttributes);
    }

    @GetMapping("/admin/service-records")
    public String serviceRecords(Model model) {
        model.addAttribute("appointments", appointmentRepository.findAllByOrderByAppointmentDateAscAppointmentTimeAsc());
        model.addAttribute("records", serviceRecordRepository.findAllByOrderByUpdatedAtDesc());
        return "admin/service-records";
    }

    @PostMapping("/admin/service-records")
    public String saveServiceRecord(
            @RequestParam Long appointmentId,
            @RequestParam String notes,
            RedirectAttributes redirectAttributes) {
        var actor = currentActorService.current();
        return runAndRedirect(() -> operationsService.saveServiceRecord(
                appointmentId, notes, actor.name(), actor.type()),
                "/admin/service-records", redirectAttributes);
    }

    @GetMapping("/admin/feedback")
    public String feedback(Model model) {
        model.addAttribute("feedback", feedbackRepository.findAllByOrderByCreatedAtDesc());
        return "admin/feedback";
    }

    @GetMapping("/admin/audit")
    public String audit(Model model) {
        model.addAttribute("events", auditRepository.findAllByOrderByOccurredAtDesc());
        return "admin/audit";
    }

    @GetMapping("/admin/reports")
    public String reports(Model model) {
        List<InventoryItem> inventory = operationsService.getInventory();
        List<Payment> payments = paymentRepository.findAllByOrderByCreatedAtDesc();
        long bookedAppointments = appointmentRepository.findAllByOrderByAppointmentDateAscAppointmentTimeAsc()
                .stream().filter(appointment -> appointment.getStatus() == AppointmentStatus.BOOKED).count();
        BigDecimal paidTotal = BigDecimal.ZERO;
        for (Payment payment : payments) {
            if (payment.getStatus() == PaymentStatus.PAID && payment.getAmount() != null) {
                paidTotal = paidTotal.add(payment.getAmount());
            }
        }
        model.addAttribute("appointmentCount", appointmentRepository.count());
        model.addAttribute("bookedAppointments", bookedAppointments);
        model.addAttribute("inventoryCount", inventory.size());
        model.addAttribute("lowStockCount", inventory.stream()
                .filter(item -> item.getQuantityOnHand() <= item.getReorderLevel()).count());
        model.addAttribute("paidTotal", paidTotal);
        model.addAttribute("pendingStaffRequests",
                staffRequestRepository.findAllByStatusOrderByCreatedAtAsc(StaffRequestStatus.PENDING).size());
        return "admin/reports";
    }

    @PostMapping("/staff/request")
    public String requestStaffAccess(
            @RequestParam String fullName,
            @RequestParam String email,
            @RequestParam String requestedRole,
            @RequestParam(required = false) String phone,
            @RequestParam(required = false) String employeeId,
            @RequestParam(required = false) String branch,
            RedirectAttributes redirectAttributes) {
        try {
            operationsService.requestStaffAccess(fullName, email, requestedRole, phone, employeeId, branch);
            redirectAttributes.addFlashAttribute("message", "Staff access request submitted for review.");
        } catch (IllegalArgumentException exception) {
            redirectAttributes.addFlashAttribute("error", exception.getMessage());
        }
        return "redirect:/admin/page2";
    }

    @PostMapping("/user/feedback")
    public String submitFeedback(
            @RequestParam(required = false) String customerName,
            @RequestParam(required = false) String email,
            @RequestParam int rating,
            @RequestParam String comment,
            RedirectAttributes redirectAttributes) {
        try {
            operationsService.submitFeedback(customerName, email, rating, comment);
            redirectAttributes.addFlashAttribute("message", "Thank you for your feedback.");
        } catch (IllegalArgumentException exception) {
            redirectAttributes.addFlashAttribute("error", exception.getMessage());
        }
        return "redirect:/user/feedback";
    }

    @GetMapping("/user/feedback")
    public String feedbackForm() {
        return "user/feedback";
    }

    private String runAndRedirect(Runnable operation, String redirect, RedirectAttributes redirectAttributes) {
        try {
            operation.run();
            redirectAttributes.addFlashAttribute("message", "Changes saved.");
        } catch (IllegalArgumentException exception) {
            redirectAttributes.addFlashAttribute("error", exception.getMessage());
        }
        return "redirect:" + redirect;
    }
}
