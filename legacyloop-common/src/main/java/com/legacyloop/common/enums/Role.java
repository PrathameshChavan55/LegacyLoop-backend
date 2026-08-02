package com.legacyloop.common.enums;

import java.util.Arrays;
import java.util.Map;

/**
 * The four authorities on the platform.
 *
 * <p>An authority is what a user may <em>do</em>. It is deliberately not named after any
 * institution's job title: a college may call the staff role "Placement Head", a bootcamp
 * "Student Success Lead", a university "Career Services Officer". Those are display labels
 * stored per institution in {@code institution_settings.staff_role_label} — they never
 * appear in {@code @PreAuthorize}.</p>
 *
 * <p><strong>Backward compatibility:</strong> the legacy names {@code ROLE_PLACEMENT_HEAD}
 * and {@code ROLE_ADMIN} still resolve through {@link #from(String)}, so tokens issued before
 * the rename, seeded role rows and existing API clients keep working.</p>
 */
public enum Role {

    ROLE_STUDENT("Student"),
    ROLE_ALUMNI("Alumni"),

    /** Institution-side staff: verifies accounts, runs drives, sees analytics. */
    ROLE_INSTITUTION_STAFF("Institution Staff"),

    /** Platform operator, above any single institution. */
    ROLE_PLATFORM_ADMIN("Platform Admin");

    /** Names accepted on input but no longer emitted. */
    private static final Map<String, Role> LEGACY_ALIASES = Map.of(
            "ROLE_PLACEMENT_HEAD", ROLE_INSTITUTION_STAFF,
            "PLACEMENT_HEAD", ROLE_INSTITUTION_STAFF,
            "ROLE_ADMIN", ROLE_PLATFORM_ADMIN,
            "ADMIN", ROLE_PLATFORM_ADMIN,
            "ROLE_STAFF", ROLE_INSTITUTION_STAFF,
            "STAFF", ROLE_INSTITUTION_STAFF);

    private final String defaultDisplayName;

    Role(String defaultDisplayName) {
        this.defaultDisplayName = defaultDisplayName;
    }

    /**
     * The label shipped out of the box. An institution overrides it in settings; nothing in
     * the security layer reads this.
     */
    public String getDefaultDisplayName() {
        return defaultDisplayName;
    }

    /** Authority without the ROLE_ prefix, for {@code hasRole()} and {@code hasAnyRole()}. */
    public String shortName() {
        return name().substring("ROLE_".length());
    }

    /**
     * Parses case-insensitively, with or without the ROLE_ prefix, and accepts the legacy
     * names. Returns {@code null} for anything unrecognised rather than throwing — an unknown
     * role in a token is ignored, not fatal.
     */
    public static Role from(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        String normalised = value.trim().toUpperCase();

        Role legacy = LEGACY_ALIASES.get(normalised);
        if (legacy != null) {
            return legacy;
        }

        String candidate = normalised.startsWith("ROLE_") ? normalised : "ROLE_" + normalised;
        return Arrays.stream(values())
                .filter(role -> role.name().equals(candidate))
                .findFirst()
                .orElse(null);
    }

    /** Roles a visitor may choose at registration. Staff and platform admin are provisioned. */
    public boolean isSelfRegisterable() {
        return this == ROLE_STUDENT || this == ROLE_ALUMNI;
    }

    /** Institution-side authority: staff or platform admin. */
    public boolean isPrivileged() {
        return this == ROLE_INSTITUTION_STAFF || this == ROLE_PLATFORM_ADMIN;
    }
}
