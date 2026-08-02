package com.legacyloop.common.validation;

import com.legacyloop.common.constant.InstitutionConstants;
import jakarta.validation.ConstraintValidatorContext;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;
import java.util.regex.PatternSyntaxException;

/**
 * Shared logic for the identifier constraints. Two annotations point at it — the current
 * {@link ValidStudentIdentifier} and the deprecated {@link ValidPrn} — and Jakarta requires
 * one validator class per annotation, so the behaviour lives here and each validator is a
 * three-line shell.
 */
abstract class AbstractIdentifierValidator {

    private static final Logger log = LoggerFactory.getLogger(AbstractIdentifierValidator.class);
    private static final Map<String, Pattern> COMPILED = new ConcurrentHashMap<>();

    private final ObjectProvider<IdentifierPatternProvider> providers;

    protected AbstractIdentifierValidator(ObjectProvider<IdentifierPatternProvider> providers) {
        this.providers = providers;
    }

    protected boolean check(String value, ConstraintValidatorContext context) {
        IdentifierPatternProvider provider = providers.getIfAvailable(IdentifierPatternProvider::defaults);

        if (value == null || value.isBlank()) {
            // Not every institution issues an identifier, so absence is only an error when
            // that institution requires one.
            return !provider.required() || fail(context, "%s is required".formatted(provider.label()));
        }

        if (compile(provider.regex()).matcher(value.trim()).matches()) {
            return true;
        }
        return fail(context, "%s must be %s".formatted(provider.label(), provider.hint()));
    }

    /**
     * The pattern comes from configuration, so an administrator can type an invalid regex.
     * That must not break registration for everyone: fall back to the permissive default and
     * log loudly.
     */
    private Pattern compile(String regex) {
        return COMPILED.computeIfAbsent(regex, expression -> {
            try {
                return Pattern.compile(expression);
            } catch (PatternSyntaxException ex) {
                log.error("Identifier regex '{}' does not compile - using the default instead. "
                        + "Correct it in institution settings.", expression, ex);
                return Pattern.compile(InstitutionConstants.DEFAULT_IDENTIFIER_REGEX);
            }
        });
    }

    private boolean fail(ConstraintValidatorContext context, String message) {
        context.disableDefaultConstraintViolation();
        context.buildConstraintViolationWithTemplate(message).addConstraintViolation();
        return false;
    }
}
