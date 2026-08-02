package com.legacyloop.core.service;

import com.legacyloop.common.event.ApplicationSubmittedEvent;
import com.legacyloop.core.dto.response.ResumeAnalysisResponse;

public interface AiAnalysisService {

    /** Runs on the RabbitMQ consumer thread, not on the request thread. */
    void analyse(ApplicationSubmittedEvent event);

    ResumeAnalysisResponse getForApplication(Long applicationId);
}
