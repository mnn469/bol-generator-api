package com.bolgen.config;

import com.bolgen.entity.*;
import com.bolgen.entity.enums.Role;
import com.bolgen.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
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

    @Override
    public void run(ApplicationArguments args) {
        // Only seed if no companies exist — safe to run on every startup
        if (companyRepository.count() > 0) {
            log.info("Data already seeded, skipping.");
            return;
        }

        log.info("Seeding test data...");

        // Create test company
        Company company = companyRepository.save(
                Company.builder()
                        .name("ABC Trading Ltd.")
                        .code("BOL")
                        .build()
        );

        // Create test user (if not already registered via /register)
        User user = userRepository.findByEmail("john@test.com").orElseGet(() ->
                userRepository.save(
                        User.builder()
                                .name("John")
                                .email("john@test.com")
                                .passwordHash(passwordEncoder.encode("secret123"))
                                .build()
                )
        );

        // Link user to company with ADMIN role
        companyUserRepository.save(
                CompanyUser.builder()
                        .company(company)
                        .user(user)
                        .role(Role.ADMIN)
                        .build()
        );

        // Create BOL sequence starting at 1
        bolSequenceRepository.save(
                BolSequence.builder()
                        .company(company)
                        .prefix("BOL")
                        .nextNumber(1)
                        .padding(6)
                        .build()
        );

        log.info("Seeded: Company '{}' (id={}) with user '{}'", company.getName(), company.getId(), user.getEmail());
    }
}
