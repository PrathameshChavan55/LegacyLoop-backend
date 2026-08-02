package com.legacyloop.common.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import org.springframework.beans.factory.ObjectProvider;

/** Backs the deprecated {@link ValidPrn}; identical behaviour to the current annotation. */
@Deprecated(since = "1.1.0", forRemoval = true)
public class LegacyPrnValidator extends AbstractIdentifierValidator
        implements ConstraintValidator<ValidPrn, String> {

    public LegacyPrnValidator(ObjectProvider<IdentifierPatternProvider> providers) {
        super(providers);
    }

    @Override
    public boolean isValid(String value, ConstraintValidatorContext context) {
        return check(value, context);
    }
}
