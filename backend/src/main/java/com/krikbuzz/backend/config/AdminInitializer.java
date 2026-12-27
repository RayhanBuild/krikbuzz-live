
package com.krikbuzz.backend.config;

import com.krikbuzz.backend.model.Role;
import com.krikbuzz.backend.model.User;
import com.krikbuzz.backend.repository.UserRepository;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
public class AdminInitializer implements CommandLineRunner {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${app.admin.email:}")
    private String adminEmail;

    @Value("${app.admin.password:}")
    private String adminPassword;

    @Value("${app.admin.name:Administrator}")
    private String adminName;

    public AdminInitializer(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder) {

        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(String... args) {

        if (adminEmail == null || adminEmail.isBlank()
                || adminPassword == null || adminPassword.isBlank()) {

            System.out.println("Admin initialization skipped: credentials not configured.");
            return;
        }

        if (adminPassword.length() < 12) {
            throw new IllegalStateException(
                    "Admin password must contain at least 12 characters."
            );
        }

        String email = adminEmail.trim().toLowerCase();

        var existingUser = userRepository.findByEmailIgnoreCase(email);

        if (existingUser.isPresent()) {

            if (existingUser.get().getRole() != Role.ADMIN) {
                throw new IllegalStateException(
                        "Configured admin email already belongs to a non-admin user."
                );
            }

            System.out.println("Admin account already exists.");
            return;
        }

        User admin = new User(
                email,
                passwordEncoder.encode(adminPassword),
                adminName.trim(),
                Role.ADMIN
        );

        userRepository.save(admin);

        System.out.println("Initial admin account created successfully.");
    }
}
