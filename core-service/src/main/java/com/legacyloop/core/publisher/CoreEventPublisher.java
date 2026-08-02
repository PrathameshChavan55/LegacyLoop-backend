package com.legacyloop.core.publisher;

import com.legacyloop.common.constant.RabbitConstants;
import com.legacyloop.common.enums.NotificationType;
import com.legacyloop.common.event.*;
import com.legacyloop.core.entity.Application;
import com.legacyloop.core.entity.Job;
import com.legacyloop.core.entity.ResumeAnalysis;
import com.legacyloop.core.entity.ResumeMetadata;
import com.legacyloop.core.service.ai.AtsAnalysisResult;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

import java.util.Map;

@Slf4j
@Component
@RequiredArgsConstructor
public class CoreEventPublisher {

    private final RabbitTemplate rabbitTemplate;

    public void publishApplicationSubmitted(Application application, ResumeMetadata resume) {
        Job job = application.getJob();
        ApplicationSubmittedEvent event = ApplicationSubmittedEvent.of(
                application.getId(), job.getId(), application.getStudentUserId(),
                job.getPostedByUserId(), resume == null ? null : resume.getS3Key(),
                job.getTitle(), job.getDescription(), job.getRequiredSkills());

        publish(RabbitConstants.JOB_EXCHANGE, RabbitConstants.RK_APPLICATION_SUBMITTED, event);

        notify(job.getPostedByUserId(), NotificationType.APPLICATION_SUBMITTED,
                "New application",
                "A student applied to %s".formatted(job.getTitle()),
                "/alumni/jobs/%d/applications".formatted(job.getId()));
    }

    public void publishApplicationStatusChanged(Application application, String previousStatus) {
        Job job = application.getJob();
        ApplicationStatusChangedEvent event = ApplicationStatusChangedEvent.of(
                application.getId(), job.getId(), application.getStudentUserId(),
                job.getTitle(), previousStatus, application.getStatus().name(),
                application.getStatusChangedBy());

        publish(RabbitConstants.JOB_EXCHANGE, RabbitConstants.RK_APPLICATION_STATUS_CHANGED, event);

        notify(application.getStudentUserId(), NotificationType.APPLICATION_STATUS_CHANGED,
                "Application update",
                "Your application for %s is now %s".formatted(job.getTitle(), application.getStatus()),
                "/student/applications/%d".formatted(application.getId()));
    }

    public void publishJobPosted(Job job) {
        publish(RabbitConstants.JOB_EXCHANGE, RabbitConstants.RK_JOB_POSTED,
                NotificationDispatchEvent.of(null, NotificationType.NEW_JOB_POSTED.name(),
                        "New opportunity",
                        "%s is hiring: %s".formatted(job.getCompany().getName(), job.getTitle()),
                        "/student/jobs/%d".formatted(job.getId()),
                        Map.of("jobId", String.valueOf(job.getId())), false));
    }

    public void publishAnalysisCompleted(ResumeAnalysis analysis, AtsAnalysisResult result) {
        ResumeAnalysisCompletedEvent event = ResumeAnalysisCompletedEvent.success(
                analysis.getId(),
                analysis.getApplication() == null ? null : analysis.getApplication().getId(),
                analysis.getStudentUserId(),
                result.atsScore(), result.matchedSkills(), result.missingSkills(),
                result.suggestions());

        publish(RabbitConstants.AI_EXCHANGE, RabbitConstants.RK_RESUME_ANALYSIS_COMPLETED, event);

        notify(analysis.getStudentUserId(), NotificationType.RESUME_ANALYSIS_READY,
                "Your ATS score is ready",
                "You scored %d/100 on that application".formatted(result.atsScore()),
                "/student/applications");
    }

    private void notify(Long recipientUserId, NotificationType type, String title,
                        String body, String actionUrl) {
        publish(RabbitConstants.NOTIFICATION_EXCHANGE, RabbitConstants.RK_NOTIFICATION_DISPATCH,
                NotificationDispatchEvent.of(recipientUserId, type.name(), title, body,
                        actionUrl, Map.of(), false));
    }

    private void publish(String exchange, String routingKey, DomainEvent event) {
        try {
            rabbitTemplate.convertAndSend(exchange, routingKey, event, message -> {
                message.getMessageProperties().setHeader(RabbitConstants.HEADER_EVENT_ID, event.eventId());
                message.getMessageProperties().setHeader(RabbitConstants.HEADER_EVENT_TYPE, event.eventType());
                message.getMessageProperties().setCorrelationId(event.correlationId());
                return message;
            });
            log.debug("Published {} -> {}", event.eventType(), routingKey);
        } catch (Exception ex) {
            // The user's action already succeeded; a broker hiccup must not undo it.
            log.error("Failed to publish {} to {}", event.eventType(), exchange, ex);
        }
    }
}
