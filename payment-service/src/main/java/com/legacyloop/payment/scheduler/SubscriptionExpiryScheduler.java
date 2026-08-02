package com.legacyloop.payment.scheduler;

import com.legacyloop.common.enums.SubscriptionStatus;
import com.legacyloop.payment.entity.Subscription;
import com.legacyloop.payment.publisher.PaymentEventPublisher;
import com.legacyloop.payment.repository.SubscriptionRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
public class SubscriptionExpiryScheduler {

    private final SubscriptionRepository subscriptionRepository;
    private final PaymentEventPublisher eventPublisher;

    /** Hourly: close out subscriptions whose window has passed and tell auth-service. */
    @Transactional
    @Scheduled(cron = "0 10 * * * *")
    public void expireSubscriptions() {
        List<Subscription> expired = subscriptionRepository
                .findExpired(SubscriptionStatus.ACTIVE, Instant.now());

        for (Subscription subscription : expired) {
            subscription.setStatus(SubscriptionStatus.EXPIRED);
            subscriptionRepository.save(subscription);
            eventPublisher.publishSubscriptionExpired(subscription);
        }
        if (!expired.isEmpty()) {
            log.info("Expired {} subscriptions", expired.size());
        }
    }
}
