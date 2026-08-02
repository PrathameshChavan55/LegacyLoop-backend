package com.legacyloop.auth.config;

import com.legacyloop.auth.entity.RoleEntity;
import com.legacyloop.auth.entity.User;
import com.legacyloop.auth.repository.RoleRepository;
import com.legacyloop.auth.repository.UserRepository;
import com.legacyloop.common.enums.Role;
import com.legacyloop.common.enums.UserStatus;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

/**
 * Creates the first administrator on startup if one does not exist.
 *
 * <p>Deliberately not a Flyway insert: that would mean a BCrypt hash committed to the
 * repository, which violates "no secrets in source code" and cannot be verified at review
 * time. Here the password comes from the environment and is encoded by the same
 * PasswordEncoder bean the login path uses, so it is guaranteed to match.</p>
 *
 * <p>Idempotent - restarting the service does nothing if the admin already exists, and it
 * never overwrites an existing password.</p>
 */
@Slf4j
@Order(2)   // after InstitutionBootstrapRunner
@Component
@RequiredArgsConstructor
public class AdminBootstrapRunner implements ApplicationRunner {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${legacyloop.bootstrap.admin.email:}")
    private String adminEmail;

    @Value("${legacyloop.bootstrap.admin.password:}")
    private String adminPassword;

    @Value("${legacyloop.bootstrap.admin.full-name:Platform Administrator}")
    private String adminFullName;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (!StringUtils.hasText(adminEmail) || !StringUtils.hasText(adminPassword)) {
            log.warn("ADMIN_EMAIL/ADMIN_PASSWORD not set - no administrator was created. "
                    + "Set them in .env and restart to bootstrap one.");
            return;
        }
        if (userRepository.existsByEmailIgnoreCase(adminEmail)) {
            log.info("Administrator {} already exists - nothing to bootstrap", adminEmail);
            return;
        }

        RoleEntity adminRole = roleRepository.findByName(Role.ROLE_PLATFORM_ADMIN)
                .orElseThrow(() -> new IllegalStateException(
                        "ROLE_PLATFORM_ADMIN missing - did the V2 migration run?"));

        User admin = User.builder()
                .email(adminEmail.trim().toLowerCase())
                .passwordHash(passwordEncoder.encode(adminPassword))
                .fullName(adminFullName)
                .status(UserStatus.ACTIVE)
                .emailVerified(true)
                .premium(false)
                .failedLoginAttempts(0)
                .build();
        admin.addRole(adminRole);
        userRepository.save(admin);

        log.info("Bootstrapped administrator {}", adminEmail);
    }
}
