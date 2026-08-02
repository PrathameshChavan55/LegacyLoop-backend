package com.legacyloop.common.constant;

/**
 * Single source of truth for the broker topology. Every publisher and every
 * {@code @RabbitListener} references these constants - never a string literal.
 */
public final class RabbitConstants {

    private RabbitConstants() {
    }

    // ---------- exchanges ----------
    public static final String USER_EXCHANGE = "legacyloop.user.exchange";
    public static final String JOB_EXCHANGE = "legacyloop.job.exchange";
    public static final String AI_EXCHANGE = "legacyloop.ai.exchange";
    public static final String PAYMENT_EXCHANGE = "legacyloop.payment.exchange";
    public static final String NOTIFICATION_EXCHANGE = "legacyloop.notification.exchange";
    public static final String DEAD_LETTER_EXCHANGE = "legacyloop.dlx";

    // ---------- routing keys ----------
    public static final String RK_USER_REGISTERED = "user.registered";
    public static final String RK_USER_VERIFIED = "user.verified";
    public static final String RK_USER_PREMIUM_CHANGED = "user.premium.changed";

    public static final String RK_APPLICATION_SUBMITTED = "application.submitted";
    public static final String RK_APPLICATION_STATUS_CHANGED = "application.status.changed";
    public static final String RK_JOB_POSTED = "job.posted";

    public static final String RK_RESUME_ANALYSIS_REQUESTED = "resume.analysis.requested";
    public static final String RK_RESUME_ANALYSIS_COMPLETED = "resume.analysis.completed";
    public static final String RK_RESUME_BUILD_REQUESTED = "resume.build.requested";
    public static final String RK_RESUME_BUILD_COMPLETED = "resume.build.completed";

    public static final String RK_PAYMENT_CAPTURED = "payment.captured";
    public static final String RK_PAYMENT_FAILED = "payment.failed";
    public static final String RK_PAYMENT_REFUNDED = "payment.refunded";
    public static final String RK_SUBSCRIPTION_EXPIRED = "subscription.expired";

    public static final String RK_NOTIFICATION_DISPATCH = "notification.dispatch";
    public static final String RK_DEAD_LETTER = "dead.letter";

    // ---------- queues ----------
    public static final String Q_CORE_USER_REGISTERED = "q.core.user-registered";
    public static final String Q_CORE_USER_VERIFIED = "q.core.user-verified";
    public static final String Q_CORE_AI_ANALYSIS = "q.core.ai-analysis";
    public static final String Q_CORE_ANALYSIS_RESULT = "q.core.analysis-result";
    public static final String Q_CORE_PAYMENT_CAPTURED = "q.core.payment-captured";

    public static final String Q_AUTH_PAYMENT_CAPTURED = "q.auth.payment-captured";
    public static final String Q_AUTH_SUBSCRIPTION_EXPIRED = "q.auth.subscription-expired";

    public static final String Q_FEED_NOTIFICATION = "q.feed.notification";
    public static final String Q_FEED_USER_PREMIUM = "q.feed.user-premium";

    public static final String Q_NOTIFICATION_EMAIL = "q.notification.email";

    public static final String DLQ_SUFFIX = ".dlq";

    public static final String HEADER_EVENT_ID = "eventId";
    public static final String HEADER_EVENT_TYPE = "eventType";
}
