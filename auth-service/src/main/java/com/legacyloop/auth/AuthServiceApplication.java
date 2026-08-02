package com.legacyloop.auth;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Owns identity: users, roles, permissions, tokens, OTP, audit trail and the premium flag
 * that gets minted into the JWT.
 *
 * <p>{@code scanBasePackages} pulls in com.legacyloop.common so GlobalExceptionHandler and
 * the shared filters are registered.</p>
 */
@EnableCaching
@EnableScheduling
@EnableDiscoveryClient
@EnableJpaAuditing(auditorAwareRef = "auditorAware")
@SpringBootApplication(scanBasePackages = {"com.legacyloop.auth", "com.legacyloop.common"})
public class AuthServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(AuthServiceApplication.class, args);
    }
}
