package com.legacyloop.payment;

import com.legacyloop.common.enums.SubscriptionStatus;
import com.legacyloop.payment.entity.Plan;
import com.legacyloop.payment.entity.Subscription;
import com.legacyloop.payment.mapper.PaymentMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;

import static org.assertj.core.api.Assertions.assertThat;

class PaymentMapperTest {

    private final PaymentMapper mapper = new PaymentMapper();

    private Plan plan() {
        return Plan.builder().id(1L).code("PREMIUM_MONTHLY").name("Premium Monthly")
                .price(new BigDecimal("199.00")).currency("INR").durationDays(30).active(true)
                .features("AI Auto-Resume Builder|Unlimited ATS analyses").build();
    }

    @Test
    @DisplayName("pipe-separated features become a list")
    void splitsFeatures() {
        assertThat(mapper.toResponse(plan()).features())
                .containsExactly("AI Auto-Resume Builder", "Unlimited ATS analyses");
    }

    @Test
    @DisplayName("an active subscription reports the days remaining")
    void reportsDaysRemaining() {
        Subscription subscription = Subscription.builder()
                .id(1L).userId(7L).plan(plan()).status(SubscriptionStatus.ACTIVE)
                .startsAt(Instant.now())
                .endsAt(Instant.now().plus(10, ChronoUnit.DAYS))
                .build();

        var response = mapper.toResponse(subscription);
        assertThat(response.active()).isTrue();
        assertThat(response.daysRemaining()).isBetween(9L, 10L);
    }

    @Test
    @DisplayName("an expired window is not active and reports zero days")
    void expiredIsNotActive() {
        Subscription subscription = Subscription.builder()
                .id(1L).userId(7L).plan(plan()).status(SubscriptionStatus.ACTIVE)
                .startsAt(Instant.now().minus(40, ChronoUnit.DAYS))
                .endsAt(Instant.now().minus(1, ChronoUnit.DAYS))
                .build();

        var response = mapper.toResponse(subscription);
        assertThat(response.active()).isFalse();
        assertThat(response.daysRemaining()).isZero();
    }
}
