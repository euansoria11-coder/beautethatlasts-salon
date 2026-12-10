package com.beautethatlasts.salon.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.beautethatlasts.salon.model.AdminAccount;
import com.beautethatlasts.salon.repository.AdminAccountRepository;

@Component
public class AdminAccountInitializer implements ApplicationRunner {

    private static final Logger LOGGER = LoggerFactory.getLogger(AdminAccountInitializer.class);

    private final AdminAccountRepository adminAccountRepository;
    private final PasswordEncoder passwordEncoder;
    private final String username;
    private final String password;
    private final String displayName;

    public AdminAccountInitializer(
            AdminAccountRepository adminAccountRepository,
            PasswordEncoder passwordEncoder,
            @Value("${salon.admin.bootstrap.username:}") String username,
            @Value("${salon.admin.bootstrap.password:}") String password,
            @Value("${salon.admin.bootstrap.display-name:Salon Administrator}") String displayName) {
        this.adminAccountRepository = adminAccountRepository;
        this.passwordEncoder = passwordEncoder;
        this.username = username;
        this.password = password;
        this.displayName = displayName;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (adminAccountRepository.count() > 0) {
            return;
        }
        if (username.isBlank() || password.isBlank()) {
            LOGGER.warn("No admin account exists. Configure DB_ADMIN_USERNAME and DB_ADMIN_PASSWORD to enable admin sign-in.");
            return;
        }
        adminAccountRepository.save(new AdminAccount(
                username.trim(), passwordEncoder.encode(password), displayName.trim()));
    }
}
