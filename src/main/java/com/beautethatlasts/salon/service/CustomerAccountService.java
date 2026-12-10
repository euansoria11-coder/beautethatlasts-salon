package com.beautethatlasts.salon.service;

import java.util.Locale;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;


import com.beautethatlasts.salon.model.Customer;
import com.beautethatlasts.salon.repository.CustomerRepository;
import com.beautethatlasts.salon.web.CustomerRegistrationForm;

@Service
public class CustomerAccountService {
    private final CustomerRepository customers;
    private final PasswordEncoder passwordEncoder;

    public CustomerAccountService(CustomerRepository customers, PasswordEncoder passwordEncoder) {
        this.customers = customers;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional(readOnly = true)
    public Customer findByEmail(String email) {
        if (email == null || email.isBlank()) {
            throw new IllegalArgumentException("Please sign in with a customer account before booking.");
        }
        return customers.findByEmail(email.trim().toLowerCase(Locale.ROOT))
                .filter(account -> account != null && account.isEnabled())
                .orElseThrow(() -> new IllegalArgumentException("Customer account not found. Please sign in again."));
    }

    @Transactional
    public Customer register(CustomerRegistrationForm form) {
        String email = form.getEmail().trim().toLowerCase(Locale.ROOT);
        if (!form.getPassword().equals(form.getConfirmPassword())) {
            throw new IllegalArgumentException("Passwords do not match.");
        }
        if (form.getPassword().length() < 8 || form.getPassword().length() > 72) {
            throw new IllegalArgumentException("Password must be 8 to 72 characters.");
        }
        Customer customer = customers.findByEmail(email).orElseGet(() ->
                new Customer(form.getFullName().trim(), email, form.getPhone().trim()));
        if (customer.getPasswordHash() != null) {
            throw new IllegalArgumentException("An account already exists for this email address.");
        }
        customer.setPasswordHash(passwordEncoder.encode(form.getPassword()));
        return customers.save(customer);
    }
}
