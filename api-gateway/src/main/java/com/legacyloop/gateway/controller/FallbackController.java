package com.legacyloop.gateway.controller;

import com.legacyloop.common.dto.ApiResponse;
import com.legacyloop.common.dto.ErrorDetail;
import com.legacyloop.common.exception.ErrorCode;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Where the circuit breaker sends traffic when a service is down. Returning a clean 503
 * with a known code lets the SPA show "Jobs are temporarily unavailable" instead of a
 * spinner that never resolves.
 */
@Slf4j
@RestController
@RequestMapping("/fallback")
public class FallbackController {

    @GetMapping("/{service}")
    public ResponseEntity<ApiResponse<Void>> get(@PathVariable String service) {
        return build(service);
    }

    @PostMapping("/{service}")
    public ResponseEntity<ApiResponse<Void>> post(@PathVariable String service) {
        return build(service);
    }

    private ResponseEntity<ApiResponse<Void>> build(String service) {
        log.error("Circuit breaker open - {} is unavailable", service);
        String message = "%s is temporarily unavailable. Please try again in a moment."
                .formatted(readable(service));
        ErrorDetail detail = new ErrorDetail(ErrorCode.SERVICE_UNAVAILABLE.getCode(), message,
                "/fallback/" + service);
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(ApiResponse.failure(detail));
    }

    private String readable(String service) {
        return switch (service) {
            case "auth" -> "Sign-in";
            case "core" -> "Jobs and applications";
            case "feed" -> "The feed";
            case "payment" -> "Payments";
            default -> "This service";
        };
    }
}
