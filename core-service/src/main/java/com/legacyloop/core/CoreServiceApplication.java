package com.legacyloop.core;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;
import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;
import org.springframework.retry.annotation.EnableRetry;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Owns the placement domain: companies, jobs, applications, referrals, profiles, resumes.
 *
 * <p>Also hosts the AI worker as an in-process RabbitMQ consumer (see consumer/ai) - the
 * SRS drew it as a separate service, but it needs the same entities and one fewer container
 * matters more than the diagram.</p>
 */
@EnableRetry
@EnableCaching
@EnableScheduling
@EnableDiscoveryClient
@EnableFeignClients(basePackages = "com.legacyloop.core.client")
@EnableJpaAuditing(auditorAwareRef = "auditorAware")
@SpringBootApplication(scanBasePackages = {"com.legacyloop.core", "com.legacyloop.common"})
public class CoreServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(CoreServiceApplication.class, args);
    }
}
