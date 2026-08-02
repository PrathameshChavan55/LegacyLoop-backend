package com.legacyloop.common.validation;

import jakarta.validation.ConstraintValidatorContext;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;

import java.util.function.Supplier;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * The point of these tests is that the SAME validator accepts an 8-digit roll number for one
 * institution and a 12-digit PRN for another, with no code change between them.
 */
class StudentIdentifierValidatorTest {

    private ConstraintValidatorContext context;

    @BeforeEach
    void setUp() {
        context = mock(ConstraintValidatorContext.class);
        var builder = mock(ConstraintValidatorContext.ConstraintViolationBuilder.class);
        when(context.buildConstraintViolationWithTemplate(anyString())).thenReturn(builder);
    }

    private StudentIdentifierValidator validatorFor(String regex, String label, boolean required) {
        IdentifierPatternProvider provider = new IdentifierPatternProvider() {
            @Override public String regex() { return regex; }
            @Override public String label() { return label; }
            @Override public String hint() { return "the configured format"; }
            @Override public boolean required() { return required; }
        };

        @SuppressWarnings("unchecked")
        ObjectProvider<IdentifierPatternProvider> providers = mock(ObjectProvider.class);
        when(providers.getIfAvailable(any(Supplier.class))).thenReturn(provider);

        return new StudentIdentifierValidator(providers);
    }

    @Test
    @DisplayName("an institution using 8-digit roll numbers")
    void acceptsRollNumbers() {
        var validator = validatorFor("^\\d{8}$", "Roll Number", true);
        assertThat(validator.isValid("20240117", context)).isTrue();
        assertThat(validator.isValid("260240320116", context)).isFalse();
    }

    @Test
    @DisplayName("an institution using 12-digit PRNs — same validator, different config")
    void acceptsTwelveDigitIdentifiers() {
        var validator = validatorFor("^\\d{12}$", "PRN", true);
        assertThat(validator.isValid("260240320116", context)).isTrue();
        assertThat(validator.isValid("20240117", context)).isFalse();
    }

    @Test
    @DisplayName("an institution using alphanumeric enrollment numbers")
    void acceptsAlphanumericEnrollment() {
        var validator = validatorFor("^[A-Z]{2}\\d{6}$", "Enrollment Number", true);
        assertThat(validator.isValid("CS202401", context)).isTrue();
        assertThat(validator.isValid("cs202401", context)).isFalse();
    }

    @Test
    @DisplayName("an institution that issues no identifier at all")
    void allowsBlankWhenNotRequired() {
        var validator = validatorFor("^\\d{8}$", "Student ID", false);
        assertThat(validator.isValid(null, context)).isTrue();
        assertThat(validator.isValid("  ", context)).isTrue();
    }

    @Test
    @DisplayName("a required identifier cannot be left blank")
    void rejectsBlankWhenRequired() {
        var validator = validatorFor("^\\d{8}$", "Roll Number", true);
        assertThat(validator.isValid(null, context)).isFalse();
    }

    @Test
    @DisplayName("a broken regex in settings falls back rather than blocking every registration")
    void survivesAnInvalidConfiguredRegex() {
        var validator = validatorFor("^[unclosed", "Student ID", true);
        assertThat(validator.isValid("ABC12345", context)).isTrue();
    }

    @Test
    void trimsSurroundingWhitespace() {
        var validator = validatorFor("^\\d{8}$", "Roll Number", true);
        assertThat(validator.isValid("  20240117  ", context)).isTrue();
    }
}
