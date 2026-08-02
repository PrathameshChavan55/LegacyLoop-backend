package com.legacyloop.common.constant;

public final class AppConstants {

    private AppConstants() {
    }

    public static final String API_V1 = "/api/v1";
    public static final String INTERNAL_V1 = "/internal/v1";

    public static final int DEFAULT_PAGE_NUMBER = 0;
    public static final int DEFAULT_PAGE_SIZE = 10;
    public static final int MAX_PAGE_SIZE = 100;
    public static final String DEFAULT_SORT_BY = "createdAt";
    public static final String DEFAULT_SORT_DIRECTION = "desc";

    /** Resume upload ceiling. Mirrored by spring.servlet.multipart.max-file-size. */
    public static final long MAX_RESUME_SIZE_BYTES = 5L * 1024 * 1024;
    public static final long MAX_IMAGE_SIZE_BYTES = 5L * 1024 * 1024;
    public static final long MAX_VIDEO_SIZE_BYTES = 50L * 1024 * 1024;

    public static final String[] ALLOWED_RESUME_TYPES = {"application/pdf"};
    public static final String[] ALLOWED_IMAGE_TYPES = {"image/jpeg", "image/png", "image/webp"};

    public static final int OTP_LENGTH = 6;
    public static final int OTP_VALIDITY_MINUTES = 10;
    public static final int OTP_MAX_ATTEMPTS = 5;

    public static final int MIN_ATS_SCORE = 0;
    public static final int MAX_ATS_SCORE = 100;

    public static final String DATE_FORMAT = "yyyy-MM-dd";
    public static final String DATE_TIME_FORMAT = "yyyy-MM-dd'T'HH:mm:ss'Z'";
}
