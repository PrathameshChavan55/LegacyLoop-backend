package com.legacyloop.common.exception;

import com.legacyloop.common.dto.ApiResponse;
import com.legacyloop.common.dto.ErrorDetail;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.servlet.NoHandlerFoundException;

import java.util.List;

/**
 * One handler for every servlet-based service. Import it with
 * {@code @Import(GlobalExceptionHandler.class)} or component-scan
 * {@code com.legacyloop.common} from the service's application class.
 *
 * <p>Nothing in here ever leaks a stack trace or an SQL message to the client -
 * the cause goes to the log, a stable code goes to the browser.</p>
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(BusinessException.class)
    public ResponseEntity<ApiResponse<Void>> handleBusiness(BusinessException ex, HttpServletRequest request) {
        ErrorCode code = ex.getErrorCode();
        if (code.getHttpStatus() >= 500) {
            log.error("[{}] {} at {}", code.getCode(), ex.getMessage(), request.getRequestURI(), ex);
        } else {
            log.warn("[{}] {} at {}", code.getCode(), ex.getMessage(), request.getRequestURI());
        }
        ErrorDetail detail = new ErrorDetail(code.getCode(), ex.getMessage(),
                request.getRequestURI(), null, ex.getDetails());
        return ResponseEntity.status(code.getHttpStatus()).body(ApiResponse.failure(detail));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiResponse<Void>> handleBodyValidation(MethodArgumentNotValidException ex,
                                                                 HttpServletRequest request) {
        List<ErrorDetail.FieldError> fieldErrors = ex.getBindingResult().getFieldErrors().stream()
                .map(fe -> new ErrorDetail.FieldError(fe.getField(), fe.getRejectedValue(), fe.getDefaultMessage()))
                .toList();
        log.warn("[{}] validation failed at {}: {}", ErrorCode.VALIDATION_FAILED.getCode(),
                request.getRequestURI(), fieldErrors);
        ErrorDetail detail = new ErrorDetail(ErrorCode.VALIDATION_FAILED.getCode(),
                ErrorCode.VALIDATION_FAILED.getDefaultMessage(), request.getRequestURI(), fieldErrors, null);
        return ResponseEntity.badRequest().body(ApiResponse.failure(detail));
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<ApiResponse<Void>> handleParamValidation(ConstraintViolationException ex,
                                                                   HttpServletRequest request) {
        List<ErrorDetail.FieldError> fieldErrors = ex.getConstraintViolations().stream()
                .map(v -> new ErrorDetail.FieldError(String.valueOf(v.getPropertyPath()),
                        v.getInvalidValue(), v.getMessage()))
                .toList();
        log.warn("[{}] constraint violation at {}", ErrorCode.VALIDATION_FAILED.getCode(), request.getRequestURI());
        ErrorDetail detail = new ErrorDetail(ErrorCode.VALIDATION_FAILED.getCode(),
                ErrorCode.VALIDATION_FAILED.getDefaultMessage(), request.getRequestURI(), fieldErrors, null);
        return ResponseEntity.badRequest().body(ApiResponse.failure(detail));
    }

    @ExceptionHandler({HttpMessageNotReadableException.class,
            MissingServletRequestParameterException.class,
            MethodArgumentTypeMismatchException.class})
    public ResponseEntity<ApiResponse<Void>> handleMalformed(Exception ex, HttpServletRequest request) {
        log.warn("[{}] malformed request at {}: {}", ErrorCode.MALFORMED_REQUEST.getCode(),
                request.getRequestURI(), ex.getMessage());
        return build(ErrorCode.MALFORMED_REQUEST, ErrorCode.MALFORMED_REQUEST.getDefaultMessage(), request);
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<ApiResponse<Void>> handleUploadSize(MaxUploadSizeExceededException ex,
                                                              HttpServletRequest request) {
        log.warn("[{}] upload too large at {}", ErrorCode.FILE_TOO_LARGE.getCode(), request.getRequestURI());
        return build(ErrorCode.FILE_TOO_LARGE, ErrorCode.FILE_TOO_LARGE.getDefaultMessage(), request);
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ApiResponse<Void>> handleAccessDenied(AccessDeniedException ex,
                                                                HttpServletRequest request) {
        log.warn("[{}] access denied at {}", ErrorCode.ACCESS_DENIED.getCode(), request.getRequestURI());
        return build(ErrorCode.ACCESS_DENIED, ErrorCode.ACCESS_DENIED.getDefaultMessage(), request);
    }

    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<ApiResponse<Void>> handleAuthentication(AuthenticationException ex,
                                                                  HttpServletRequest request) {
        log.warn("[{}] unauthenticated call to {}", ErrorCode.UNAUTHENTICATED.getCode(), request.getRequestURI());
        return build(ErrorCode.UNAUTHENTICATED, ErrorCode.UNAUTHENTICATED.getDefaultMessage(), request);
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ApiResponse<Void>> handleDataIntegrity(DataIntegrityViolationException ex,
                                                                 HttpServletRequest request) {
        // Never surface the raw SQL/constraint name to the client.
        log.error("[{}] data integrity violation at {}", ErrorCode.CONSTRAINT_VIOLATION.getCode(),
                request.getRequestURI(), ex);
        return build(ErrorCode.CONSTRAINT_VIOLATION, ErrorCode.CONSTRAINT_VIOLATION.getDefaultMessage(), request);
    }

    @ExceptionHandler(OptimisticLockingFailureException.class)
    public ResponseEntity<ApiResponse<Void>> handleOptimisticLock(OptimisticLockingFailureException ex,
                                                                  HttpServletRequest request) {
        log.warn("[{}] optimistic lock clash at {}", ErrorCode.CONCURRENT_UPDATE.getCode(), request.getRequestURI());
        return build(ErrorCode.CONCURRENT_UPDATE, ErrorCode.CONCURRENT_UPDATE.getDefaultMessage(), request);
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<ApiResponse<Void>> handleMethod(HttpRequestMethodNotSupportedException ex,
                                                          HttpServletRequest request) {
        return build(ErrorCode.METHOD_NOT_ALLOWED, ErrorCode.METHOD_NOT_ALLOWED.getDefaultMessage(), request);
    }

    @ExceptionHandler(NoHandlerFoundException.class)
    public ResponseEntity<ApiResponse<Void>> handleNoHandler(NoHandlerFoundException ex,
                                                             HttpServletRequest request) {
        return build(ErrorCode.RESOURCE_NOT_FOUND, "No endpoint " + request.getRequestURI(), request);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiResponse<Void>> handleUnexpected(Exception ex, HttpServletRequest request) {
        log.error("[{}] unhandled exception at {}", ErrorCode.INTERNAL_ERROR.getCode(),
                request.getRequestURI(), ex);
        return build(ErrorCode.INTERNAL_ERROR, ErrorCode.INTERNAL_ERROR.getDefaultMessage(), request);
    }

    private ResponseEntity<ApiResponse<Void>> build(ErrorCode code, String message, HttpServletRequest request) {
        ErrorDetail detail = new ErrorDetail(code.getCode(), message, request.getRequestURI());
        return ResponseEntity.status(HttpStatus.valueOf(code.getHttpStatus())).body(ApiResponse.failure(detail));
    }
}
