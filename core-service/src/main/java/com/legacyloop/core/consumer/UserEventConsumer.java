package com.legacyloop.core.consumer;

import com.legacyloop.common.constant.RabbitConstants;
import com.legacyloop.common.event.UserRegisteredEvent;
import com.legacyloop.core.entity.ProcessedEvent;
import com.legacyloop.core.repository.ProcessedEventRepository;
import com.legacyloop.core.service.ProfileService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

/** Creates the domain profile when auth-service says a user registered. */
@Slf4j
@Component
@RequiredArgsConstructor
public class UserEventConsumer {

    private final ProfileService profileService;
    private final ProcessedEventRepository processedEventRepository;

    @Transactional
    @RabbitListener(queues = RabbitConstants.Q_CORE_USER_REGISTERED)
    public void onUserRegistered(UserRegisteredEvent event) {
        if (event.eventId() != null && processedEventRepository.existsByEventId(event.eventId())) {
            return;
        }
        profileService.createFromRegistration(event);
        record(event.eventId(), event.eventType());
    }

    @Transactional
    @RabbitListener(queues = RabbitConstants.Q_CORE_USER_VERIFIED)
    public void onUserVerified(UserRegisteredEvent event) {
        // Registration may have been missed (broker restart); this is the safety net.
        profileService.createFromRegistration(event);
        log.debug("User {} verified", event.userId());
    }

    private void record(String eventId, String eventType) {
        if (eventId == null) {
            return;
        }
        processedEventRepository.save(ProcessedEvent.builder()
                .eventId(eventId)
                .eventType(eventType)
                .processedAt(Instant.now())
                .build());
    }
}
