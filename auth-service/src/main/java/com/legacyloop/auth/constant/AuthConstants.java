package com.legacyloop.auth.constant;

import java.time.Duration;

public final class AuthConstants {

    private AuthConstants() {
    }

    public static final int MAX_FAILED_LOGIN_ATTEMPTS = 5;
    public static final Duration ACCOUNT_LOCK_DURATION = Duration.ofMinutes(15);

    /** Anti-spam on OTP resend. */
    public static final int MAX_OTP_REQUESTS_PER_HOUR = 5;
    public static final Duration OTP_RESEND_WINDOW = Duration.ofHours(1);

    public static final Duration PROCESSED_EVENT_RETENTION = Duration.ofDays(7);

    // audit actions
    public static final String ACTION_REGISTER = "USER_REGISTER";
    public static final String ACTION_VERIFY_EMAIL = "EMAIL_VERIFIED";
    public static final String ACTION_LOGIN = "USER_LOGIN";
    public static final String ACTION_LOGOUT = "USER_LOGOUT";
    public static final String ACTION_TOKEN_REFRESH = "TOKEN_REFRESH";
    public static final String ACTION_TOKEN_REUSE_DETECTED = "REFRESH_TOKEN_REUSE";
    public static final String ACTION_PASSWORD_RESET = "PASSWORD_RESET";
    public static final String ACTION_PASSWORD_CHANGE = "PASSWORD_CHANGE";
    public static final String ACTION_PROFILE_UPDATE = "PROFILE_UPDATE";
    public static final String ACTION_USER_APPROVED = "USER_APPROVED";
    public static final String ACTION_USER_SUSPENDED = "USER_SUSPENDED";
    public static final String ACTION_USER_REACTIVATED = "USER_REACTIVATED";
    public static final String ACTION_PREMIUM_GRANTED = "PREMIUM_GRANTED";
    public static final String ACTION_PREMIUM_REVOKED = "PREMIUM_REVOKED";
}
