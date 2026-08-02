package com.legacyloop.payment.dto.response;

import java.math.BigDecimal;
import java.time.Instant;

public record PaymentResponse(
        Long id,
        String planName,
        BigDecimal amount,
        String currency,
        String status,
        String gatewayOrderId,
        String gatewayPaymentId,
        String invoiceNumber,
        String failureReason,
        Instant capturedAt,
        Instant createdAt) {
}
