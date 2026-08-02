package com.legacyloop.common.event;

import org.slf4j.MDC;

import java.time.Instant;
import java.util.UUID;

import static com.legacyloop.common.constant.SecurityConstants.MDC_CORRELATION_ID;

/** Helper so publishers never hand-roll ids or timestamps. */
public final class EventFactory {

    private EventFactory() {
    }

    public static String newEventId() {
        return UUID.randomUUID().toString();
    }

    public static Instant now() {
        return Instant.now();
    }

    public static String correlationId() {
        String fromMdc = MDC.get(MDC_CORRELATION_ID);
        return fromMdc != null ? fromMdc : newEventId();
    }
}
