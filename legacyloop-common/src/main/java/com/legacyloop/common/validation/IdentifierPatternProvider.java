package com.legacyloop.common.validation;

import com.legacyloop.common.constant.InstitutionConstants;

/**
 * Supplies the identifier rules to the validator.
 *
 * <p>Declared in common so the validator has no dependency on auth-service. Each service
 * contributes an implementation: auth-service reads institution settings from its database,
 * the others read the cached public config. When no bean is present the default applies, so
 * a service that does not care about identifiers still starts.</p>
 */
public interface IdentifierPatternProvider {

    /** Regex the current institution requires. */
    String regex();

    /** Label used in the error message, e.g. "Roll Number". */
    String label();

    /** Human-readable format hint, e.g. "8 digits". */
    String hint();

    /** Whether the identifier must be present at all. Not every institution issues one. */
    boolean required();

    /** Used when nothing has been configured yet. */
    static IdentifierPatternProvider defaults() {
        return new IdentifierPatternProvider() {
            @Override public String regex() { return InstitutionConstants.DEFAULT_IDENTIFIER_REGEX; }
            @Override public String label() { return InstitutionConstants.DEFAULT_IDENTIFIER_LABEL; }
            @Override public String hint() { return InstitutionConstants.DEFAULT_IDENTIFIER_HINT; }
            @Override public boolean required() { return true; }
        };
    }
}
