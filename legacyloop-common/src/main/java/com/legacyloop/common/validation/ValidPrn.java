package com.legacyloop.common.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

import java.lang.annotation.Documented;
import java.lang.annotation.Retention;
import java.lang.annotation.Target;

import static java.lang.annotation.ElementType.ANNOTATION_TYPE;
import static java.lang.annotation.ElementType.FIELD;
import static java.lang.annotation.ElementType.PARAMETER;
import static java.lang.annotation.RetentionPolicy.RUNTIME;

/**
 * @deprecated PRN is one institution's name for a student identifier, not a universal
 * concept. Use {@link ValidStudentIdentifier}, which validates against whatever pattern the
 * institution configured.
 *
 * <p>Retained so existing code compiles. It now delegates to the configurable validator, so
 * behaviour follows institution settings rather than the old hardcoded 12-digit rule.</p>
 */
@Deprecated(since = "1.1.0", forRemoval = true)
@Documented
@Constraint(validatedBy = LegacyPrnValidator.class)
@Target({FIELD, PARAMETER, ANNOTATION_TYPE})
@Retention(RUNTIME)
public @interface ValidPrn {

    String message() default "Enter a valid student identifier";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
