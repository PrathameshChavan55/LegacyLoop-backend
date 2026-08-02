package com.legacyloop.feed.client;

import com.legacyloop.common.constant.SecurityConstants;
import feign.Request;
import feign.RequestInterceptor;
import feign.Retryer;
import org.slf4j.MDC;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;

import java.util.concurrent.TimeUnit;

public class FeignConfig {

    @Value("${legacyloop.security.internal-api-key}")
    private String internalApiKey;

    @Bean
    public RequestInterceptor internalCallInterceptor() {
        return template -> {
            template.header(SecurityConstants.HEADER_INTERNAL_API_KEY, internalApiKey);
            String correlationId = MDC.get(SecurityConstants.MDC_CORRELATION_ID);
            if (correlationId != null) {
                template.header(SecurityConstants.HEADER_CORRELATION_ID, correlationId);
            }
        };
    }

    @Bean
    public Request.Options requestOptions() {
        return new Request.Options(2, TimeUnit.SECONDS, 5, TimeUnit.SECONDS, true);
    }

    @Bean
    public Retryer retryer() {
        return new Retryer.Default(500, 2000, 3);
    }
}
