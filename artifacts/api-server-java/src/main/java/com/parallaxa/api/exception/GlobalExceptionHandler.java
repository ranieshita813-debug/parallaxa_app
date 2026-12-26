package com.parallaxa.api.exception;

import com.parallaxa.api.dto.ApiResponse;
import com.parallaxa.api.dto.ErrorDetail;
import com.parallaxa.api.util.ApiVersionUtil;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;

import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Centralized exception handler for all REST controllers.
 * Guarantees a consistent {@link ApiResponse} error shape across all API versions.
 */
@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(ApiException.class)
    public ResponseEntity<ApiResponse<Void>> handleApiException(
            ApiException ex, HttpServletRequest request) {

        String requestId = UUID.randomUUID().toString();
        log.warn("API error [{}] {}: {}", requestId, ex.getErrorCode(), ex.getMessage());

        ErrorDetail detail = ErrorDetail.of(
                ex.getHttpStatus().value(),
                ex.getErrorCode(),
                ex.getMessage(),
                request.getRequestURI(),
                ApiVersionUtil.extractVersion(request)
        );
        detail.setRequestId(requestId);

        ApiResponse<Void> response = ApiResponse.<Void>error(
                ex.getHttpStatus(),
                ex.getMessage(),
                request.getRequestURI()
        )
                .version(ApiVersionUtil.extractVersion(request))
                .path(request.getRequestURI());

        // Attach the error detail as data so clients can parse structured errors
        return ResponseEntity.status(ex.getHttpStatus())
                .body(response);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiResponse<Void>> handleValidationExceptions(
            MethodArgumentNotValidException ex, HttpServletRequest request) {

        String requestId = UUID.randomUUID().toString();
        String[] fieldErrors = ex.getBindingResult().getFieldErrors().stream()
                .map(FieldError::getDefaultMessage)
                .toArray(String[]::new);

        log.warn("Validation error [{}] {}", requestId, String.join("; ", fieldErrors));

        ErrorDetail detail = ErrorDetail.of(
                HttpStatus.BAD_REQUEST.value(),
                ErrorCode.VALIDATION_FAILED.name(),
                "Request validation failed",
                request.getRequestURI(),
                ApiVersionUtil.extractVersion(request)
        );
        detail.setRequestId(requestId);
        detail.setValidationErrors(fieldErrors);

        ApiResponse<Void> response = ApiResponse.<Void>error(
                HttpStatus.BAD_REQUEST,
                "Request validation failed",
                request.getRequestURI()
        )
                .version(ApiVersionUtil.extractVersion(request))
                .path(request.getRequestURI());

        return ResponseEntity.badRequest().body(response);
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ApiResponse<Void>> handleIllegalArgument(
            IllegalArgumentException ex, HttpServletRequest request) {

        String requestId = UUID.randomUUID().toString();
        log.warn("Illegal argument [{}] {}", requestId, ex.getMessage());

        ErrorDetail detail = ErrorDetail.of(
                HttpStatus.BAD_REQUEST.value(),
                ErrorCode.INVALID_FIELD_VALUE.name(),
                ex.getMessage(),
                request.getRequestURI(),
                ApiVersionUtil.extractVersion(request)
        );
        detail.setRequestId(requestId);

        ApiResponse<Void> response = ApiResponse.<Void>error(
                HttpStatus.BAD_REQUEST,
                ex.getMessage(),
                request.getRequestURI()
        )
                .version(ApiVersionUtil.extractVersion(request))
                .path(request.getRequestURI());

        return ResponseEntity.badRequest().body(response);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiResponse<Void>> handleGeneric(
            Exception ex, HttpServletRequest request) {

        String requestId = UUID.randomUUID().toString();
        log.error("Unexpected error [{}] {}", requestId, ex.getMessage(), ex);

        ErrorDetail detail = ErrorDetail.of(
                HttpStatus.INTERNAL_SERVER_ERROR.value(),
                ErrorCode.INTERNAL_SERVER_ERROR.name(),
                "An unexpected error occurred",
                request.getRequestURI(),
                ApiVersionUtil.extractVersion(request)
        );
        detail.setRequestId(requestId);

        ApiResponse<Void> response = ApiResponse.<Void>error(
                HttpStatus.INTERNAL_SERVER_ERROR,
                "An unexpected error occurred",
                request.getRequestURI()
        )
                .version(ApiVersionUtil.extractVersion(request))
                .path(request.getRequestURI());

        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
    }
}
