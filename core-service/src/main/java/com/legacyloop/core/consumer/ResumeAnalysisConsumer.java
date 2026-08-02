package com.legacyloop.core.consumer;

import com.legacyloop.common.constant.RabbitConstants;
import com.legacyloop.common.event.ApplicationSubmittedEvent;
import com.legacyloop.core.entity.ProcessedEvent;
import com.legacyloop.core.repository.ProcessedEventRepository;
import com.legacyloop.core.service.AiAnalysisService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

/**
 * The AI worker's front door. This is the {@code ai-worker-service} from the SRS, running
 * in-process: same queue, same asynchrony, one fewer container to keep alive.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ResumeAnalysisConsumer {

    private final AiAnalysisService aiAnalysisService;
    private final ProcessedEventRepository processedEventRepository;

    @Transactional
    @RabbitListener(queues = RabbitConstants.Q_CORE_AI_ANALYSIS)
    public void onApplicationSubmitted(ApplicationSubmittedEvent event) {
        if (event.eventId() != null && processedEventRepository.existsByEventId(event.eventId())) {
            log.info("Duplicate delivery of {} - already analysed", event.eventId());
            return;
        }
        log.info("Analysing application {} for student {}", event.applicationId(), event.studentUserId());

        aiAnalysisService.analyse(event);

        if (event.eventId() != null) {
            processedEventRepository.save(ProcessedEvent.builder()
                    .eventId(event.eventId())
                    .eventType(event.eventType())
                    .processedAt(Instant.now())
                    .build());
        }
    }
}
