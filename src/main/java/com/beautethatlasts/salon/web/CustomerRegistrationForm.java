package com.beautethatlasts.salon.web;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public class CustomerRegistrationForm {
    @NotBlank @Size(max = 120)
    private String fullName;
    @NotBlank @Email @Size(max = 254)
    private String email;
    @NotBlank @Pattern(regexp = "^[+]?[0-9\\s()-]{7,30}$", message = "Enter a valid phone number.")
    private String phone;
    @NotBlank @Size(min = 8, max = 72, message = "Password must be 8 to 72 characters.")
    private String password;
    @NotBlank
    private String confirmPassword;

    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }
    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }
    public String getConfirmPassword() { return confirmPassword; }
    public void setConfirmPassword(String confirmPassword) { this.confirmPassword = confirmPassword; }
}
