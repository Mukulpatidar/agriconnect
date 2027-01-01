package com.agriconnect.config;

import com.agriconnect.entity.ContactVisibility;
import com.agriconnect.entity.Role;
import com.agriconnect.entity.User;
import com.agriconnect.repository.UserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * Dev-only admin bootstrap from environment variables (DEV_ADMIN_EMAIL, DEV_ADMIN_PASSWORD).
 * Never active in prod. Requires password >= 16 characters when configured.
 */
@Component
@Profile("dev")
@Order(2)
public class DevAdminSeeder implements CommandLineRunner {
    private final UserRepository users;
    private final PasswordEncoder passwordEncoder;
    private final String email;
    private final String password;

    public DevAdminSeeder(UserRepository users, PasswordEncoder passwordEncoder,
            @Value("${DEV_ADMIN_EMAIL:}") String email,
            @Value("${DEV_ADMIN_PASSWORD:}") String password) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
        this.email = email == null ? "" : email.trim();
        this.password = password;
    }

    @Override
    public void run(String... args) {
        if (email.isBlank() && (password == null || password.isBlank())) return;
        if (email.isBlank() || password == null || password.length() < 16) {
            throw new IllegalStateException(
                    "Set both DEV_ADMIN_EMAIL and a DEV_ADMIN_PASSWORD of at least 16 characters");
        }
        var existing = users.findByEmailIgnoreCase(email);
        if (existing.isPresent()) {
            if (existing.get().getRole() != Role.ADMIN) {
                throw new IllegalStateException("DEV_ADMIN_EMAIL is already registered as a non-admin user");
            }
            return;
        }

        User admin = new User();
        admin.setName("Development Administrator");
        admin.setEmail(email.toLowerCase());
        admin.setPasswordHash(passwordEncoder.encode(password));
        admin.setMobile("9000000000");
        admin.setRole(Role.ADMIN);
        admin.setDistrict("Development");
        admin.setPreferredLanguage("English");
        admin.setContactVisibility(ContactVisibility.HIDDEN);
        users.save(admin);
    }
}
