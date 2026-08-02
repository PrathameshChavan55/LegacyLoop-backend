package com.legacyloop.common.constant;

public final class SecurityConstants {

    private SecurityConstants() {
    }

    public static final String AUTH_HEADER = "Authorization";
    public static final String BEARER_PREFIX = "Bearer ";

    /**
     * Headers the gateway injects after it has validated the JWT. The gateway strips any
     * client-supplied copy of these first - they must never be trusted from outside.
     */
    public static final String HEADER_USER_ID = "X-User-Id";
    public static final String HEADER_USER_EMAIL = "X-User-Email";
    public static final String HEADER_USER_ROLES = "X-User-Roles";
    public static final String HEADER_USER_PREMIUM = "X-User-Premium";
    public static final String HEADER_CORRELATION_ID = "X-Correlation-Id";
    public static final String HEADER_INTERNAL_API_KEY = "X-Internal-Api-Key";

    public static final String ROLE_PREFIX = "ROLE_";
    public static final String ROLE_DELIMITER = ",";

    public static final String CLAIM_EMAIL = "email";
    public static final String CLAIM_ROLES = "roles";
    public static final String CLAIM_PERMISSIONS = "permissions";
    public static final String CLAIM_PREMIUM = "premium";
    public static final String CLAIM_TOKEN_TYPE = "type";

    public static final String MDC_CORRELATION_ID = "correlationId";
    public static final String MDC_USER_ID = "userId";

    public static final String JWT_BLOCKLIST_PREFIX = "blocklist:jti:";
}
