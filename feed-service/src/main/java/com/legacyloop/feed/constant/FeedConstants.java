package com.legacyloop.feed.constant;

import java.time.Duration;

public final class FeedConstants {

    private FeedConstants() {
    }

    public static final String TYPE_POST = "POST";
    public static final String TYPE_ANNOUNCEMENT = "ANNOUNCEMENT";

    public static final Duration TRENDING_WINDOW = Duration.ofDays(7);
    public static final int TRENDING_LIMIT = 10;

    // STOMP destinations
    public static final String TOPIC_FEED = "/topic/feed";
    public static final String QUEUE_NOTIFICATIONS = "/queue/notifications";
    public static final String QUEUE_MESSAGES = "/queue/messages";
    public static final String QUEUE_CONNECTIONS = "/queue/connections";

    // Chat attachments - notes, slides, screenshots passed between students.
    public static final long MAX_ATTACHMENT_BYTES = 10L * 1024 * 1024;
    public static final String[] ALLOWED_ATTACHMENT_TYPES = {
            "application/pdf", "image/png", "image/jpeg", "image/webp", "image/gif"
    };
}
