package com.legacyloop.payment.mapper;

import com.legacyloop.payment.dto.response.PaymentResponse;
import com.legacyloop.payment.dto.response.PlanResponse;
import com.legacyloop.payment.dto.response.SubscriptionResponse;
import com.legacyloop.payment.entity.Payment;
import com.legacyloop.payment.entity.Plan;
import com.legacyloop.payment.entity.Subscription;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;
import java.util.Arrays;
import java.util.List;

@Component
public class PaymentMapper {

    public PlanResponse toResponse(Plan plan) {
        if (plan == null) {
            return null;
        }
        List<String> features = plan.getFeatures() == null ? List.of()
                : Arrays.stream(plan.getFeatures().split("\\|"))
                .map(String::trim).filter(feature -> !feature.isEmpty()).toList();

        return new PlanResponse(plan.getId(), plan.getCode(), plan.getName(),
                plan.getDescription(), plan.getPrice(), plan.getCurrency(),
                plan.getDurationDays(), features);
    }

    public PaymentResponse toResponse(Payment payment) {
        if (payment == null) {
            return null;
        }
        return new PaymentResponse(payment.getId(),
                payment.getPlan() == null ? null : payment.getPlan().getName(),
                payment.getAmount(), payment.getCurrency(), payment.getStatus().name(),
                payment.getGatewayOrderId(), payment.getGatewayPaymentId(),
                payment.getInvoiceNumber(), payment.getFailureReason(),
                payment.getCapturedAt(), payment.getCreatedAt());
    }

    public SubscriptionResponse toResponse(Subscription subscription) {
        if (subscription == null) {
            return null;
        }
        long days = subscription.getEndsAt().isAfter(Instant.now())
                ? Duration.between(Instant.now(), subscription.getEndsAt()).toDays()
                : 0;
        return new SubscriptionResponse(subscription.getId(),
                subscription.getPlan() == null ? null : subscription.getPlan().getName(),
                subscription.getStatus().name(), subscription.getStartsAt(),
                subscription.getEndsAt(), subscription.isCurrentlyActive(), days);
    }
}
