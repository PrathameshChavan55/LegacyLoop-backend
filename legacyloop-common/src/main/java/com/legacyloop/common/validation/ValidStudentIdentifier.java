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
 * Validates whatever the institution calls its student identifier — roll number, enrollment
 * number, registration number, admission number, PRN — against the pattern that institution
 * configured.
 *
 * <p>The pattern is resolved at validation time from institution settings, not compiled in.
 * That is the whole point: an institution with 8-digit roll numbers and one with 12-digit
 * PRNs run the same binary.</p>
 */
@Documented
@Constraint(validatedBy = StudentIdentifierValidator.class)
@Target({FIELD, PARAMETER, ANNOTATION_TYPE})
@Retention(RUNTIME)
public @interface ValidStudentIdentifier {

    /** Overridden at runtime with the institution's own label and hint. */
    String message() default "Enter a valid student identifier";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
