package com.legacyloop.feed;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;
import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.data.mongodb.config.EnableMongoAuditing;

/**
 * Owns MongoDB and every WebSocket connection on the platform.
 *
 * <p>Core-service and payment-service never open a socket - they publish a
 * notification.dispatch event and this service pushes it to the browser. One session
 * registry, one place to debug.</p>
 */
@EnableCaching
@EnableDiscoveryClient
@EnableMongoAuditing
@EnableFeignClients(basePackages = "com.legacyloop.feed.client")
@SpringBootApplication(scanBasePackages = {"com.legacyloop.feed", "com.legacyloop.common"})
public class FeedServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(FeedServiceApplication.class, args);
    }
}
