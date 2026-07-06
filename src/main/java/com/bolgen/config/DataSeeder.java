package com.bolgen.config;

import com.bolgen.entity.*;
import com.bolgen.entity.enums.Role;
import com.bolgen.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class DataSeeder implements ApplicationRunner {

    private final CompanyRepository companyRepository;
    private final UserRepository userRepository;
    private final CompanyUserRepository companyUserRepository;
    private final BolSequenceRepository bolSequenceRepository;
    private final PasswordEncoder passwordEncoder;

    // Read from application.yml — can be overridden via environment variables
    @Value("${app.admin.name}")
    private String adminName;

    @Value("${app.admin.email}")
    private String adminEmail;

    @Value("${app.admin.password}")
    private String adminPassword;

    @Override
    public void run(ApplicationArguments args) {
        // Only seed if no users exist — safe to run on every startup
        if (userRepository.count() > 0) {
            log.info("Data already seeded, skipping.");
            return;
        }

        log.info("First startup detected — creating default admin user...");

        // Create default admin user from environment/config values
        User admin = userRepository.save(
                User.builder()
                        .name(adminName)
                        .email(adminEmail)
                        .passwordHash(passwordEncoder.encode(adminPassword))
                        .build()
        );

        // Create a default bootstrap company so the admin has ROLE_ADMIN on first login
        Company defaultCompany = companyRepository.save(
                Company.builder()
                        .name("Default Company")
                        .code("DEFAULT")
                        .build()
        );

        bolSequenceRepository.save(
                BolSequence.builder()
                        .company(defaultCompany)
                        .prefix("DEFAULT")
                        .nextNumber(1)
                        .padding(6)
                        .build()
        );

        companyUserRepository.save(
                CompanyUser.builder()
                        .company(defaultCompany)
                        .user(admin)
                        .role(Role.ADMIN)
                        .build()
        );

        log.info("─────────────────────────────────────────");
        log.info("Default admin created:");
        log.info("  Email:    {}", adminEmail);
        log.info("  Password: {}", adminPassword);
        log.info("  ⚠ Change this password after first login!");
        log.info("Default company created: 'Default Company' (id={})", defaultCompany.getId());
        log.info("Admin has ROLE_ADMIN — use the Admin panel to set up your real company.");
        log.info("─────────────────────────────────────────");
    }
}
