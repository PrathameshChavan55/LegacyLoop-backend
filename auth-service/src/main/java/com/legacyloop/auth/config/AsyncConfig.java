package com.legacyloop.auth.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableAsync;

import java.util.concurrent.Executor;
import java.util.concurrent.Executors;

/**
 * Email sending must never block a login response. Virtual threads (Java 21) make an
 * unbounded pool cheap here.
 */
@Configuration
@EnableAsync
public class AsyncConfig {

    @Bean("mailExecutor")
    public Executor mailExecutor() {
        return Executors.newVirtualThreadPerTaskExecutor();
    }
}
