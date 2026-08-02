package com.legacyloop.payment.dto.response;

import java.math.BigDecimal;

/** Everything the Razorpay checkout widget needs. The key secret is never included. */
public record OrderResponse(
        Long paymentId,
        String orderId,
        String razorpayKeyId,
        BigDecimal amount,
        int amountInPaise,
        String currency,
        String planName,
        String customerEmail) {
}
