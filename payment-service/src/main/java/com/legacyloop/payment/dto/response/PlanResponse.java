package com.legacyloop.payment.dto.response;

import java.math.BigDecimal;
import java.util.List;

public record PlanResponse(
        Long id,
        String code,
        String name,
        String description,
        BigDecimal price,
        String currency,
        int durationDays,
        List<String> features) {
}
