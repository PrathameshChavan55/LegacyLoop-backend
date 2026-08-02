package com.legacyloop.common.exception;

/**
 * Stable, service-prefixed error codes. The HTTP status is an int, not Spring's HttpStatus,
 * so this enum stays dependency-free and usable from the WebFlux gateway too.
 */
public enum ErrorCode {

    // ---------- generic (LL-GEN) ----------
    INTERNAL_ERROR("LL-GEN-001", 500, "Something went wrong. Please try again."),
    VALIDATION_FAILED("LL-GEN-002", 400, "Request validation failed."),
    RESOURCE_NOT_FOUND("LL-GEN-003", 404, "Requested resource was not found."),
    METHOD_NOT_ALLOWED("LL-GEN-004", 405, "HTTP method not supported for this endpoint."),
    MALFORMED_REQUEST("LL-GEN-005", 400, "Request body could not be read."),
    CONSTRAINT_VIOLATION("LL-GEN-006", 409, "Operation violates a data constraint."),
    CONCURRENT_UPDATE("LL-GEN-007", 409, "This record was updated by someone else. Reload and retry."),
    RATE_LIMIT_EXCEEDED("LL-GEN-008", 429, "Too many requests. Slow down."),
    SERVICE_UNAVAILABLE("LL-GEN-009", 503, "A downstream service is temporarily unavailable."),

    // ---------- auth (LL-AUTH) ----------
    INVALID_CREDENTIALS("LL-AUTH-001", 401, "Invalid email or password."),
    EMAIL_ALREADY_EXISTS("LL-AUTH-002", 409, "An account with this email already exists."),
    ACCOUNT_NOT_VERIFIED("LL-AUTH-003", 403, "Verify your email before logging in."),
    ACCOUNT_PENDING_APPROVAL("LL-AUTH-004", 403, "Your account is awaiting placement head approval."),
    ACCOUNT_SUSPENDED("LL-AUTH-005", 403, "This account has been suspended."),
    TOKEN_EXPIRED("LL-AUTH-006", 401, "Session expired. Please log in again."),
    TOKEN_INVALID("LL-AUTH-007", 401, "Invalid authentication token."),
    REFRESH_TOKEN_REUSED("LL-AUTH-008", 401, "Session revoked for security reasons. Please log in again."),
    OTP_INVALID("LL-AUTH-009", 400, "Incorrect OTP."),
    OTP_EXPIRED("LL-AUTH-010", 400, "This OTP has expired. Request a new one."),
    OTP_ATTEMPTS_EXCEEDED("LL-AUTH-011", 429, "Too many incorrect attempts. Request a new OTP."),
    ACCESS_DENIED("LL-AUTH-012", 403, "You do not have permission to perform this action."),
    UNAUTHENTICATED("LL-AUTH-013", 401, "Authentication required."),
    IDENTIFIER_ALREADY_REGISTERED("LL-AUTH-014", 409, "That student identifier is already registered."),

    // ---------- core (LL-CORE) ----------
    JOB_NOT_FOUND("LL-CORE-001", 404, "Job not found."),
    JOB_CLOSED("LL-CORE-002", 409, "This job is no longer accepting applications."),
    ALREADY_APPLIED("LL-CORE-003", 409, "You have already applied to this job."),
    APPLICATION_NOT_FOUND("LL-CORE-004", 404, "Application not found."),
    INVALID_STATUS_TRANSITION("LL-CORE-005", 409, "That status change is not allowed."),
    NOT_RESOURCE_OWNER("LL-CORE-006", 403, "You can only modify your own records."),
    PROFILE_INCOMPLETE("LL-CORE-007", 409, "Complete your profile before applying."),
    INSTITUTION_NOT_FOUND("LL-CORE-020", 404, "Institution not found."),
    INSTITUTION_INACTIVE("LL-CORE-021", 403, "This institution is not active."),
    ACADEMIC_STRUCTURE_IN_USE("LL-CORE-022", 409, "This record is referenced by existing students and cannot be removed."),
    RESUME_REQUIRED("LL-CORE-008", 409, "Upload a resume before applying."),
    REFERRAL_SLOTS_EXHAUSTED("LL-CORE-009", 409, "No referral slots remain for this job."),
    COMPANY_NOT_FOUND("LL-CORE-010", 404, "Company not found."),
    DRIVE_NOT_FOUND("LL-CORE-011", 404, "Placement drive not found."),
    SCHEDULE_CONFLICT("LL-CORE-012", 409, "This slot conflicts with an existing schedule."),
    FILE_TOO_LARGE("LL-CORE-013", 413, "File exceeds the maximum allowed size."),
    UNSUPPORTED_FILE_TYPE("LL-CORE-014", 415, "Unsupported file type."),
    FILE_UPLOAD_FAILED("LL-CORE-015", 500, "File upload failed. Please retry."),
    RESUME_PARSE_FAILED("LL-CORE-016", 422, "Could not read text from this PDF. Try a text-based resume."),
    AI_PROVIDER_ERROR("LL-CORE-017", 502, "The AI service did not respond. Please retry."),
    PREMIUM_REQUIRED("LL-CORE-018", 402, "This feature is available to premium members."),
    EXPORT_FAILED("LL-CORE-019", 500, "Report export failed."),

    // ---------- feed (LL-FEED) ----------
    POST_NOT_FOUND("LL-FEED-001", 404, "Post not found."),
    COMMENT_NOT_FOUND("LL-FEED-002", 404, "Comment not found."),
    ALREADY_REACTED("LL-FEED-003", 409, "You have already reacted to this post."),
    PIN_NOT_PERMITTED("LL-FEED-004", 403, "Only institution staff can pin announcements."),
    MEDIA_UPLOAD_FAILED("LL-FEED-005", 500, "Media upload failed."),
    CONVERSATION_NOT_FOUND("LL-FEED-006", 404, "Conversation not found."),
    SOCKET_UNAUTHORIZED("LL-FEED-007", 401, "WebSocket handshake rejected."),

    // ---------- payment (LL-PAY) ----------
    PLAN_NOT_FOUND("LL-PAY-001", 404, "Plan not found."),
    ORDER_CREATION_FAILED("LL-PAY-002", 502, "Could not create the payment order."),
    INVALID_WEBHOOK_SIGNATURE("LL-PAY-003", 400, "Webhook signature verification failed."),
    PAYMENT_NOT_FOUND("LL-PAY-004", 404, "Payment record not found."),
    ALREADY_SUBSCRIBED("LL-PAY-005", 409, "You already have an active subscription."),
    REFUND_WINDOW_CLOSED("LL-PAY-006", 409, "The refund window for this payment has closed."),
    REFUND_FAILED("LL-PAY-007", 502, "Refund could not be processed.");

    private final String code;
    private final int httpStatus;
    private final String defaultMessage;

    ErrorCode(String code, int httpStatus, String defaultMessage) {
        this.code = code;
        this.httpStatus = httpStatus;
        this.defaultMessage = defaultMessage;
    }

    public String getCode() {
        return code;
    }

    public int getHttpStatus() {
        return httpStatus;
    }

    public String getDefaultMessage() {
        return defaultMessage;
    }
}
