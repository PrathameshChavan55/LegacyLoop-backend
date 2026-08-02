package com.legacyloop.common.dto;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.util.List;
import java.util.Map;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record ErrorDetail(
        String code,
        String message,
        String path,
        List<FieldError> fieldErrors,
        Map<String, Object> details) {

    public ErrorDetail(String code, String message, String path) {
        this(code, message, path, null, null);
    }

    public record FieldError(String field, Object rejectedValue, String message) {
    }
}
