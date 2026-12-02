package com.relief.auth;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.util.Locale;

/** Creates the first coordinator account from ADMIN_EMAIL / ADMIN_PASSWORD, if it does not exist yet. */
@Slf4j
@Component
@RequiredArgsConstructor
public class AdminSeeder implements CommandLineRunner {
    private final AppUserRepository users;
    private final PasswordEncoder encoder;

    @Value("${app.admin.email:}")
    private String email;

    @Value("${app.admin.password:}")
    private String password;

    @Override
    public void run(String... args) {
        if (email.isBlank() || password.length() < 8) {
            log.warn("No coordinator account created. Set ADMIN_EMAIL and ADMIN_PASSWORD (8+ characters) to create one.");
            return;
        }
        String normalized = email.trim().toLowerCase(Locale.ROOT);
        if (users.existsByEmailIgnoreCase(normalized)) {
            return;
        }
        AppUser u = new AppUser();
        u.setName("Coordinator");
        u.setEmail(normalized);
        u.setPasswordHash(encoder.encode(password));
        u.setRole(Role.COORDINATOR);
        users.save(u);
        log.info("Coordinator account created for {}", normalized);
    }
}
