package com.legacyloop.gateway;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;

/**
 * The single entry point. Nothing reaches a business service except through here.
 *
 * <p>Responsibilities: JWT validation, blocklist check, identity header injection,
 * rate limiting, CORS, correlation ids, circuit-breaker fallbacks and routing.</p>
 */
@EnableDiscoveryClient
@SpringBootApplication
public class ApiGatewayApplication {

    public static void main(String[] args) {
        SpringApplication.run(ApiGatewayApplication.class, args);
    }
}
