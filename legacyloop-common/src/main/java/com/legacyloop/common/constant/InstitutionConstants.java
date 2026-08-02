package com.legacyloop.common.constant;

/**
 * Fallbacks used only until an institution has been configured. Every one of these is
 * overridden by {@code institution_settings}; none of them names a real institution.
 */
public final class InstitutionConstants {

    private InstitutionConstants() {
    }

    public static final String DEFAULT_INSTITUTION_CODE = "DEFAULT";
    public static final String DEFAULT_INSTITUTION_NAME = "Your Institution";
    public static final String DEFAULT_THEME_COLOR = "#1F3BB3";

    /** Neutral by design: an institution names its own identifier. */
    public static final String DEFAULT_IDENTIFIER_LABEL = "Student ID";

    /** Permissive on purpose — a shipped default must never reject a valid new institution. */
    public static final String DEFAULT_IDENTIFIER_REGEX = "^[A-Za-z0-9/-]{4,32}$";
    public static final String DEFAULT_IDENTIFIER_HINT = "4–32 letters, digits, hyphen or slash";

    public static final String DEFAULT_STAFF_ROLE_LABEL = "Institution Staff";
    public static final String DEFAULT_BATCH_LABEL = "Batch";
    public static final String DEFAULT_PROGRAM_LABEL = "Program";
    public static final String DEFAULT_DEPARTMENT_LABEL = "Department";

    /** Request attribute / JWT claim carrying the tenant, used from Phase 2 onward. */
    public static final String CLAIM_INSTITUTION_ID = "institutionId";
    public static final String HEADER_INSTITUTION_ID = "X-Institution-Id";

    public static final String CACHE_INSTITUTION_CONFIG = "institutionConfig";
}
