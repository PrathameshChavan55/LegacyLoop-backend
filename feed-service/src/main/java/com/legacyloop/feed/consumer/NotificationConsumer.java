package com.legacyloop.feed.consumer;

import com.legacyloop.common.constant.RabbitConstants;
import com.legacyloop.common.event.NotificationDispatchEvent;
import com.legacyloop.feed.document.ProcessedEvent;
import com.legacyloop.feed.repository.ProcessedEventRepository;
import com.legacyloop.feed.service.NotificationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

import java.time.Instant;

/** Where notifications from every other service arrive. */
@Slf4j
@Component
@RequiredArgsConstructor
public class NotificationConsumer {

    private final NotificationService notificationService;
    private final ProcessedEventRepository processedEventRepository;

    @RabbitListener(queues = RabbitConstants.Q_FEED_NOTIFICATION)
    public void onNotification(NotificationDispatchEvent event) {
        if (event.eventId() != null && processedEventRepository.existsByEventId(event.eventId())) {
            log.debug("Duplicate notification {} ignored", event.eventId());
            return;
        }

        notificationService.dispatch(event);

        if (event.eventId() != null) {
            processedEventRepository.save(ProcessedEvent.builder()
                    .eventId(event.eventId())
                    .eventType(event.eventType())
                    .processedAt(Instant.now())
                    .build());
        }
    }
}
