package com.legacyloop.common.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import org.springframework.web.multipart.MultipartFile;

import java.util.Arrays;

public class ValidFileValidator implements ConstraintValidator<ValidFile, MultipartFile> {

    private String[] allowedTypes;
    private long maxSizeBytes;
    private boolean required;

    @Override
    public void initialize(ValidFile annotation) {
        this.allowedTypes = annotation.allowedTypes();
        this.maxSizeBytes = annotation.maxSizeBytes();
        this.required = annotation.required();
    }

    @Override
    public boolean isValid(MultipartFile file, ConstraintValidatorContext context) {
        if (file == null || file.isEmpty()) {
            return !required || fail(context, "File is required");
        }
        if (file.getSize() > maxSizeBytes) {
            return fail(context, "File exceeds the maximum size of %d MB".formatted(maxSizeBytes / (1024 * 1024)));
        }
        String contentType = file.getContentType();
        boolean typeOk = contentType != null
                && Arrays.stream(allowedTypes).anyMatch(allowed -> allowed.equalsIgnoreCase(contentType));
        if (!typeOk) {
            return fail(context, "Allowed file types: %s".formatted(String.join(", ", allowedTypes)));
        }
        return true;
    }

    private boolean fail(ConstraintValidatorContext context, String message) {
        context.disableDefaultConstraintViolation();
        context.buildConstraintViolationWithTemplate(message).addConstraintViolation();
        return false;
    }
}
