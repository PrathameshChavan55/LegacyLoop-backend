package com.legacyloop.core.service.impl;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.legacyloop.common.event.ApplicationSubmittedEvent;
import com.legacyloop.common.exception.ResourceNotFoundException;
import com.legacyloop.core.constant.CoreConstants;
import com.legacyloop.core.dto.response.ResumeAnalysisResponse;
import com.legacyloop.core.entity.Application;
import com.legacyloop.core.entity.ResumeAnalysis;
import com.legacyloop.core.mapper.CoreMapper;
import com.legacyloop.core.publisher.CoreEventPublisher;
import com.legacyloop.core.repository.ApplicationRepository;
import com.legacyloop.core.repository.ResumeAnalysisRepository;
import com.legacyloop.core.service.AiAnalysisService;
import com.legacyloop.core.service.ai.AiClient;
import com.legacyloop.core.service.ai.AiClientResolver;
import com.legacyloop.core.service.ai.AtsAnalysisResult;
import com.legacyloop.core.service.ai.AtsPromptBuilder;
import com.legacyloop.core.util.SkillUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

/**
 * The AI worker. Runs on the RabbitMQ consumer thread.
 *
 * <p>Failure policy: if the configured provider errors, retry once with the offline
 * evaluator. Only if that also fails is the analysis marked FAILED - the student then sees
 * an explanatory message instead of a spinner that never resolves.</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AiAnalysisServiceImpl implements AiAnalysisService {

    private final ApplicationRepository applicationRepository;
    private final ResumeAnalysisRepository analysisRepository;
    private final AiClientResolver clientResolver;
    private final AtsPromptBuilder promptBuilder;
    private final CoreEventPublisher eventPublisher;
    private final ObjectMapper objectMapper;
    private final CoreMapper mapper;

    @Override
    @Transactional
    public void analyse(ApplicationSubmittedEvent event) {
        Application application = applicationRepository.findDetailedById(event.applicationId())
                .orElse(null);
        if (application == null) {
            log.warn("Application {} vanished before analysis - skipping", event.applicationId());
            return;
        }
        if (analysisRepository.findByApplicationId(application.getId()).isPresent()) {
            log.info("Application {} already analysed", application.getId());
            return;
        }

        String resumeText = application.getResume() == null ? null
                : application.getResume().getExtractedText();

        if (resumeText == null || resumeText.isBlank()) {
            persistFailure(application, event, "No resume text was available to analyse");
            return;
        }

        String systemPrompt = promptBuilder.systemPrompt();
        String userPrompt = promptBuilder.userPrompt(resumeText, event.jobTitle(),
                event.jobDescription(), event.requiredSkills());

        AiClient client = clientResolver.primary();
        AtsAnalysisResult result;
        String provider;

        try {
            result = parse(client.complete(systemPrompt, userPrompt));
            provider = client.providerName();
        } catch (Exception primaryFailure) {
            log.error("AI provider {} failed for application {} - falling back",
                    client.providerName(), application.getId(), primaryFailure);
            try {
                AiClient fallback = clientResolver.fallback();
                result = parse(fallback.complete(systemPrompt, userPrompt));
                provider = fallback.providerName();
            } catch (Exception fallbackFailure) {
                log.error("Fallback evaluator also failed for application {}",
                        application.getId(), fallbackFailure);
                persistFailure(application, event, "The analysis service is unavailable");
                return;
            }
        }

        ResumeAnalysis analysis = ResumeAnalysis.builder()
                .application(application)
                .studentUserId(application.getStudentUserId())
                .atsScore(result.atsScore())
                .matchedSkills(SkillUtil.toCsv(result.matchedSkills()))
                .missingSkills(SkillUtil.toCsv(result.missingSkills()))
                .suggestions(result.suggestions())
                .aiProvider(provider)
                .status(CoreConstants.ANALYSIS_COMPLETED)
                .completedAt(Instant.now())
                .build();
        ResumeAnalysis saved = analysisRepository.save(analysis);

        log.info("Application {} scored {} by {}", application.getId(), result.atsScore(), provider);
        eventPublisher.publishAnalysisCompleted(saved, result);
    }

    /**
     * Models sometimes wrap JSON in a markdown fence despite being told not to, so strip it
     * before parsing rather than failing the whole analysis over a formatting habit.
     */
    private AtsAnalysisResult parse(String raw) throws com.fasterxml.jackson.core.JsonProcessingException {
        String cleaned = raw == null ? "" : raw.trim();
        if (cleaned.startsWith("```")) {
            cleaned = cleaned.replaceAll("^```(?:json)?", "").replaceAll("```$", "").trim();
        }
        int start = cleaned.indexOf('{');
        int end = cleaned.lastIndexOf('}');
        if (start >= 0 && end > start) {
            cleaned = cleaned.substring(start, end + 1);
        }
        return objectMapper.readValue(cleaned, AtsAnalysisResult.class);
    }

    private void persistFailure(Application application, ApplicationSubmittedEvent event, String reason) {
        ResumeAnalysis analysis = ResumeAnalysis.builder()
                .application(application)
                .studentUserId(event.studentUserId())
                .status(CoreConstants.ANALYSIS_FAILED)
                .failureReason(reason)
                .completedAt(Instant.now())
                .build();
        analysisRepository.save(analysis);
        log.warn("Analysis failed for application {}: {}", application.getId(), reason);
    }

    @Override
    @Transactional(readOnly = true)
    public ResumeAnalysisResponse getForApplication(Long applicationId) {
        return analysisRepository.findByApplicationId(applicationId)
                .map(mapper::toResponse)
                .orElseThrow(() -> new ResourceNotFoundException("Analysis", "applicationId", applicationId));
    }
}
