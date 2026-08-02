package com.legacyloop.common.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import org.springframework.beans.factory.ObjectProvider;

public class StudentIdentifierValidator extends AbstractIdentifierValidator
        implements ConstraintValidator<ValidStudentIdentifier, String> {

    public StudentIdentifierValidator(ObjectProvider<IdentifierPatternProvider> providers) {
        super(providers);
    }

    @Override
    public boolean isValid(String value, ConstraintValidatorContext context) {
        return check(value, context);
    }
}
