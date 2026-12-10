package com.beautethatlasts.salon;

import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;
import java.security.Principal;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.SessionAttributes;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.web.bind.support.SessionStatus;

import com.beautethatlasts.salon.model.Appointment;
import com.beautethatlasts.salon.model.AppointmentStatus;
import com.beautethatlasts.salon.service.AppointmentService;
import com.beautethatlasts.salon.service.CustomerAccountService;
import com.beautethatlasts.salon.web.BookingForm;

import jakarta.validation.Valid;

@Controller
@SessionAttributes("bookingForm")
public class SalonController {

    private final AppointmentService appointmentService;
    private final CustomerAccountService customerAccountService;

    public SalonController(AppointmentService appointmentService, CustomerAccountService customerAccountService) {
        this.appointmentService = appointmentService;
        this.customerAccountService = customerAccountService;
    }

    @GetMapping("/admin/page1") public String admin1() { return "admin/adminpage01"; }
    @GetMapping("/admin/page2") public String admin2() { return "admin/adminpage02"; }
    @GetMapping("/admin/page3") public String admin3(Model model) {
        model.addAttribute("appointments", appointmentService.getAppointments());
        return "admin/adminpage03";
    }
    @GetMapping("/admin/page4") public String admin4(Model model) {
        model.addAttribute("appointments", appointmentService.getAppointments());
        model.addAttribute("statuses", AppointmentStatus.values());
        return "admin/adminpage04";
    }
    @GetMapping("/admin/page5") public String admin5() { return "redirect:/admin/page4"; }
    @GetMapping({"/admin/page6", "/admin/page7"}) public String adminServices() { return "redirect:/admin/services"; }
    @GetMapping({"/admin/page8", "/admin/page9"}) public String adminServiceRecords() { return "redirect:/admin/service-records"; }
    @GetMapping({"/admin/page10", "/admin/page11", "/admin/page12", "/admin/page13"})
    public String adminPayments() { return "redirect:/admin/payments"; }
    @GetMapping({"/admin/page14", "/admin/page15", "/admin/page16", "/admin/page17",
            "/admin/page18", "/admin/page19", "/admin/page20"})
    public String adminInventory() { return "redirect:/admin/inventory"; }
    @GetMapping("/admin/page21") public String adminReports() { return "redirect:/admin/reports"; }

    @ModelAttribute("bookingForm")
    public BookingForm bookingForm() {
        return new BookingForm();
    }

    @GetMapping("/")
    public String home() {
        return "redirect:/user/page1";
    }

    @GetMapping("/user/page1") public String user1() { return "user/userpage01"; }

    @GetMapping("/user/page2")
    public String user2(Model model, @ModelAttribute("bookingForm") BookingForm form, Principal principal) {
        populateCustomerDetails(form, principal);
        addBookingOptions(model);
        return "user/userpage02";
    }

    @PostMapping("/user/review")
    public String reviewBooking(
            @Valid @ModelAttribute("bookingForm") BookingForm form,
            BindingResult bindingResult,
            Model model,
            Principal principal) {
        populateCustomerDetails(form, principal);
        Optional<AppointmentService.ServiceOption> service = validateBookingBusinessRules(form, bindingResult);
        if (bindingResult.hasErrors()) {
            addBookingOptions(model);
            return "user/userpage02";
        }

        model.addAttribute("service", service.orElseThrow());
        return "user/userpage03";
    }

    @GetMapping("/user/page3")
    public String user3(
            @ModelAttribute("bookingForm") BookingForm form,
            Model model,
            RedirectAttributes redirectAttributes,
            Principal principal) {
        populateCustomerDetails(form, principal);
        if (!form.isComplete()) {
            redirectAttributes.addFlashAttribute("bookingError", "Please complete your booking details first.");
            return "redirect:/user/page2";
        }
        return appointmentService.getService(form.getServiceCode())
                .map(service -> {
                    model.addAttribute("service", service);
                    return "user/userpage03";
                })
                .orElseGet(() -> {
                    redirectAttributes.addFlashAttribute("bookingError", "Choose a valid salon service.");
                    return "redirect:/user/page2";
                });
    }

    @GetMapping("/user/page4")
    public String user4(
            @ModelAttribute("bookingForm") BookingForm form,
            Model model,
            RedirectAttributes redirectAttributes,
            Principal principal) {
        populateCustomerDetails(form, principal);
        if (!form.isComplete()) {
            redirectAttributes.addFlashAttribute("bookingError",
                    "Please complete your booking details before confirming.");
            return "redirect:/user/page2";
        }
        Optional<AppointmentService.ServiceOption> service = appointmentService.getService(form.getServiceCode());
        if (service.isEmpty()) {
            redirectAttributes.addFlashAttribute("bookingError",
                    "The selected salon service is unavailable. Please choose another service.");
            return "redirect:/user/page2";
        }
        addConfirmationModel(model, service.get());
        if (form.getAppointmentDate().isBefore(LocalDate.now())) {
            model.addAttribute("openConfirmDialog", true);
            model.addAttribute("confirmationError", "Choose today or a future appointment date.");
        }
        return "user/userpage04";
    }

    @PostMapping("/appointments")
    public String createAppointment(
            @Valid @ModelAttribute("bookingForm") BookingForm form,
            BindingResult bindingResult,
            @RequestParam(defaultValue = "false") boolean confirmSubmission,
            SessionStatus sessionStatus,
            RedirectAttributes redirectAttributes,
            Model model,
            Principal principal) {
        populateCustomerDetails(form, principal);
        if (!confirmSubmission && !form.hasSessionSelection() && bindingResult.hasErrors()) {
            redirectAttributes.addFlashAttribute("bookingError",
                    "Your booking session expired or is incomplete. Please enter your booking details.");
            return "redirect:/user/page2";
        }

        Optional<AppointmentService.ServiceOption> service = validateBookingBusinessRules(form, bindingResult);
        if (bindingResult.hasErrors()) {
            addConfirmationModel(model, service.orElse(null));
            model.addAttribute("openConfirmDialog", true);
            return "user/userpage04";
        }

        try {
            Appointment appointment = appointmentService.createBooking(form, principal.getName());
            sessionStatus.setComplete();
            return "redirect:/user/page5?reference=" + appointment.getReference();
        } catch (IllegalArgumentException exception) {
            bindingResult.reject("booking.error", exception.getMessage());
            addConfirmationModel(model, service.orElse(null));
            model.addAttribute("openConfirmDialog", true);
            return "user/userpage04";
        }
    }

    @GetMapping("/user/page5")
    public String user5(@RequestParam(required = false) String reference, Model model, Principal principal) {
        if (reference == null || reference.isBlank()) {
            return "redirect:/user/page2";
        }

        try {
            UUID.fromString(reference);
        } catch (IllegalArgumentException exception) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Appointment not found.");
        }

        Appointment appointment = appointmentService.findByReference(reference)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Appointment not found."));
        if (!appointment.getCustomer().getEmail().equalsIgnoreCase(principal.getName())) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Appointment not found.");
        }
        model.addAttribute("appointment", appointment);
        return "user/userpage05";
    }

    @GetMapping("/user/page6") public String user6() { return "redirect:/user/feedback"; }
    @GetMapping("/user/page7") public String user7() { return "user/userpage07"; }


    private void populateCustomerDetails(BookingForm form, Principal principal) {
        if (principal == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Please sign in before booking.");
        }
        var customer = customerAccountService.findByEmail(principal.getName());
        form.setFullName(customer.getFullName());
        form.setEmail(customer.getEmail());
        form.setPhone(customer.getPhone());
    }

    private Optional<AppointmentService.ServiceOption> validateBookingBusinessRules(
            BookingForm form, BindingResult bindingResult) {
        if (form.getAppointmentDate() != null && form.getAppointmentDate().isBefore(LocalDate.now())) {
            bindingResult.rejectValue("appointmentDate", "booking.date.past",
                    "Choose today or a future appointment date.");
        }
        Optional<AppointmentService.ServiceOption> service = appointmentService.getService(form.getServiceCode());
        if (form.getServiceCode() != null && !form.getServiceCode().isBlank() && service.isEmpty()) {
            bindingResult.rejectValue("serviceCode", "booking.service.invalid", "Choose a valid salon service.");
        }
        return service;
    }

    private void addConfirmationModel(Model model, AppointmentService.ServiceOption service) {
        addBookingOptions(model);
        model.addAttribute("service", service);
    }

    private void addBookingOptions(Model model) {
        model.addAttribute("services", appointmentService.getServices());
        model.addAttribute("minDate", LocalDate.now().toString());
    }
}
