package com.beautethatlasts.salon.web;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import java.security.Principal;

import com.beautethatlasts.salon.repository.AppointmentRepository;
import com.beautethatlasts.salon.repository.PaymentRepository;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.beautethatlasts.salon.service.CustomerAccountService;

import jakarta.validation.Valid;

@Controller
public class CustomerAccountController {
    private final CustomerAccountService accountService;
    private final AppointmentRepository appointments;
    private final PaymentRepository payments;

    public CustomerAccountController(CustomerAccountService accountService,
            AppointmentRepository appointments, PaymentRepository payments) {
        this.accountService = accountService;
        this.appointments = appointments;
        this.payments = payments;
    }

    @GetMapping("/customer/register")
    public String registrationPage(Model model) {
        if (!model.containsAttribute("registrationForm")) {
            model.addAttribute("registrationForm", new CustomerRegistrationForm());
        }
        return "user/customer-register";
    }

    @PostMapping("/customer/register")
    public String register(@Valid @ModelAttribute("registrationForm") CustomerRegistrationForm form,
            BindingResult result, RedirectAttributes redirect) {
        if (result.hasErrors()) return "user/customer-register";
        try {
            accountService.register(form);
            redirect.addFlashAttribute("registrationSuccess", "Account created. You can now sign in.");
            return "redirect:/user/page1";
        } catch (IllegalArgumentException ex) {
            result.reject("registration.error", ex.getMessage());
            return "user/customer-register";
        }
    }

    @GetMapping("/customer/account")
    public String account(Model model, Principal principal) {
        var customer = accountService.findByEmail(principal.getName());
        model.addAttribute("customer", customer);
        model.addAttribute("appointments", appointments
                .findAllByCustomer_IdOrderByAppointmentDateDescAppointmentTimeDesc(customer.getId()));
        model.addAttribute("payments", payments
                .findAllByAppointment_Customer_IdOrderByCreatedAtDesc(customer.getId()));
        return "user/customer-dashboard";
    }
}
