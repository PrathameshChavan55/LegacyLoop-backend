package com.legacyloop.config;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.config.server.EnableConfigServer;

/**
 * Centralised configuration for every service. Start this SECOND (after Eureka).
 *
 * <p>Serves the YAML files in ../config-repo using the "native" profile - a git backend is
 * the production option, but native keeps the whole config in the same repository, which is
 * what you want for a demo and for local development.</p>
 *
 * <p>Check it is working: {@code curl http://localhost:8888/auth-service/dev}</p>
 */
@EnableConfigServer
@SpringBootApplication
public class ConfigServerApplication {

    public static void main(String[] args) {
        SpringApplication.run(ConfigServerApplication.class, args);
    }
}
