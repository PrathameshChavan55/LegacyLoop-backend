package com.legacyloop.common.exception;

import java.util.Map;

public class ResourceNotFoundException extends BusinessException {

    public ResourceNotFoundException(ErrorCode errorCode) {
        super(errorCode);
    }

    public ResourceNotFoundException(String resource, String field, Object value) {
        super(ErrorCode.RESOURCE_NOT_FOUND,
                "%s not found with %s: %s".formatted(resource, field, value),
                Map.of("resource", resource, "field", field, "value", String.valueOf(value)));
    }
}
