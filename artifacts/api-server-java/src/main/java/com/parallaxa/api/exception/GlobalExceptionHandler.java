package com.parallaxa.api.exception;

import com.parallaxa.api.dto.ApiResponse;
import com.parallaxa.api.dto.ErrorDetail;
import com.parallaxa.api.util.ApiVersionUtil;
import jakarta.persistence.EntityNotFoundException;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.validation.FieldError;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.support.MissingServletRequestPartException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.util.NoSuchElementException;
import java.util.UUID;

/**
 * Centralized exception handler for all REST controllers.
 * Guarantees a consistent {@link ApiResponse} error shape across all API versions.
 */
@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(ApiException.class)
    public ResponseEntity<ApiResponse<ErrorDetail>> handleApiException(
            ApiException ex, HttpServletRequest request) {

        String requestId = UUID.randomUUID().toString();
        log.warn("API error [{}] {}: {}", requestId, ex.getErrorCode(), ex.getMessage());

        return buildError(ex.getHttpStatus(), ex.getErrorCode(), ex.getMessage(), request, requestId, null);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiResponse<ErrorDetail>> handleValidationExceptions(
            MethodArgumentNotValidException ex, HttpServletRequest request) {

        String requestId = UUID.randomUUID().toString();
        String[] fieldErrors = ex.getBindingResult().getFieldErrors().stream()
                .map(FieldError::getDefaultMessage)
                .toArray(String[]::new);

        log.warn("Validation error [{}] {}", requestId, String.join("; ", fieldErrors));

        return buildError(
                HttpStatus.BAD_REQUEST,
                ErrorCode.VALIDATION_FAILED.name(),
                "Request validation failed",
                request,
                requestId,
                fieldErrors
        );
    }

    @ExceptionHandler({
            MissingServletRequestParameterException.class,
            MissingServletRequestPartException.class,
            HttpMessageNotReadableException.class,
            MethodArgumentTypeMismatchException.class
    })
    public ResponseEntity<ApiResponse<ErrorDetail>> handleBadRequestExceptions(
            Exception ex, HttpServletRequest request) {

        String requestId = UUID.randomUUID().toString();
        log.warn("Bad request [{}] {}", requestId, ex.getMessage());

        return buildError(
                HttpStatus.BAD_REQUEST,
                ErrorCode.VALIDATION_FAILED.name(),
                ex.getMessage(),
                request,
                requestId,
                null
        );
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<ApiResponse<ErrorDetail>> handleMaxUploadSize(
            MaxUploadSizeExceededException ex, HttpServletRequest request) {

        String requestId = UUID.randomUUID().toString();
        return buildError(
                HttpStatus.BAD_REQUEST,
                ErrorCode.FILE_TOO_LARGE.name(),
                ErrorCode.FILE_TOO_LARGE.getMessage(),
                request,
                requestId,
                null
        );
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<ApiResponse<ErrorDetail>> handleMethodNotSupported(
            HttpRequestMethodNotSupportedException ex, HttpServletRequest request) {

        String requestId = UUID.randomUUID().toString();
        return buildError(
                HttpStatus.METHOD_NOT_ALLOWED,
                "METHOD_NOT_ALLOWED",
                ex.getMessage(),
                request,
                requestId,
                null
        );
    }

    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    public ResponseEntity<ApiResponse<ErrorDetail>> handleUnsupportedMediaType(
            HttpMediaTypeNotSupportedException ex, HttpServletRequest request) {

        String requestId = UUID.randomUUID().toString();
        return buildError(
                HttpStatus.UNSUPPORTED_MEDIA_TYPE,
                "UNSUPPORTED_MEDIA_TYPE",
                ex.getMessage(),
                request,
                requestId,
                null
        );
    }

    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<ApiResponse<ErrorDetail>> handleNoResourceFound(
            NoResourceFoundException ex, HttpServletRequest request) {

        String requestId = UUID.randomUUID().toString();
        return buildError(
                HttpStatus.NOT_FOUND,
                ErrorCode.RESOURCE_NOT_FOUND.name(),
                "Endpoint or resource not found",
                request,
                requestId,
                null
        );
    }

    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<ApiResponse<ErrorDetail>> handleAuthenticationException(
            AuthenticationException ex, HttpServletRequest request) {

        String requestId = UUID.randomUUID().toString();
        log.warn("Authentication error [{}] {}", requestId, ex.getMessage());

        return buildError(
                HttpStatus.UNAUTHORIZED,
                ErrorCode.INVALID_CREDENTIALS.name(),
                ex.getMessage() != null ? ex.getMessage() : "Invalid credentials",
                request,
                requestId,
                null
        );
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ApiResponse<ErrorDetail>> handleAccessDenied(
            AccessDeniedException ex, HttpServletRequest request) {

        String requestId = UUID.randomUUID().toString();
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        boolean isUnauthenticated = auth == null || !auth.isAuthenticated() || auth instanceof AnonymousAuthenticationToken;

        if (isUnauthenticated) {
            return buildError(
                    HttpStatus.UNAUTHORIZED,
                    ErrorCode.UNAUTHORIZED.name(),
                    "Authentication required.",
                    request,
                    requestId,
                    null
            );
        }

        return buildError(
                HttpStatus.FORBIDDEN,
                ErrorCode.FORBIDDEN.name(),
                ex.getMessage() != null ? ex.getMessage() : ErrorCode.FORBIDDEN.getMessage(),
                request,
                requestId,
                null
        );
    }

    @ExceptionHandler({EntityNotFoundException.class, NoSuchElementException.class})
    public ResponseEntity<ApiResponse<ErrorDetail>> handleNotFound(
            Exception ex, HttpServletRequest request) {

        String requestId = UUID.randomUUID().toString();
        return buildError(
                HttpStatus.NOT_FOUND,
                ErrorCode.RESOURCE_NOT_FOUND.name(),
                ex.getMessage() != null ? ex.getMessage() : "Resource not found",
                request,
                requestId,
                null
        );
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ApiResponse<ErrorDetail>> handleIllegalArgument(
            IllegalArgumentException ex, HttpServletRequest request) {

        String requestId = UUID.randomUUID().toString();
        String msg = ex.getMessage() != null ? ex.getMessage() : "Invalid request";
        String lower = msg.toLowerCase();

        HttpStatus status = HttpStatus.BAD_REQUEST;
        String code = ErrorCode.INVALID_FIELD_VALUE.name();
        if (lower.contains("already") || lower.contains("taken") || lower.contains("in use")) {
            status = HttpStatus.CONFLICT;
            code = ErrorCode.RESOURCE_CONFLICT.name();
        }

        log.warn("Illegal argument [{}] {}", requestId, msg);
        return buildError(status, code, msg, request, requestId, null);
    }

    @ExceptionHandler(IllegalStateException.class)
    public ResponseEntity<ApiResponse<ErrorDetail>> handleIllegalState(
            IllegalStateException ex, HttpServletRequest request) {

        String requestId = UUID.randomUUID().toString();
        String msg = ex.getMessage() != null ? ex.getMessage() : "Forbidden";
        HttpStatus status = msg.toLowerCase().contains("frozen") ? HttpStatus.FORBIDDEN : HttpStatus.BAD_REQUEST;
        String code = status == HttpStatus.FORBIDDEN ? ErrorCode.ACCOUNT_DISABLED.name() : ErrorCode.INVALID_FIELD_VALUE.name();

        return buildError(status, code, msg, request, requestId, null);
    }

    @ExceptionHandler(RuntimeException.class)
    public ResponseEntity<ApiResponse<ErrorDetail>> handleRuntimeException(
            RuntimeException ex, HttpServletRequest request) {

        String requestId = UUID.randomUUID().toString();
        String msg = ex.getMessage() != null ? ex.getMessage() : "Unexpected error";
        String lower = msg.toLowerCase();

        HttpStatus status = HttpStatus.INTERNAL_SERVER_ERROR;
        String code = ErrorCode.INTERNAL_SERVER_ERROR.name();

        if (lower.contains("not found")) {
            status = HttpStatus.NOT_FOUND;
            code = ErrorCode.RESOURCE_NOT_FOUND.name();
        } else if (lower.contains("unauthorized")) {
            status = HttpStatus.UNAUTHORIZED;
            code = ErrorCode.UNAUTHORIZED.name();
        } else if (lower.contains("forbidden") || lower.contains("private") || lower.contains("frozen")) {
            status = HttpStatus.FORBIDDEN;
            code = ErrorCode.FORBIDDEN.name();
        } else if (lower.contains("invalid") || lower.contains("not set up") || lower.contains("not enabled") || lower.contains("cannot")) {
            status = HttpStatus.BAD_REQUEST;
            code = ErrorCode.INVALID_FIELD_VALUE.name();
        } else {
            log.error("Unhandled runtime error [{}] {}", requestId, msg, ex);
            msg = "An unexpected error occurred";
        }

        return buildError(status, code, msg, request, requestId, null);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiResponse<ErrorDetail>> handleGeneric(
            Exception ex, HttpServletRequest request) {

        String requestId = UUID.randomUUID().toString();
        log.error("Unexpected error [{}] {}", requestId, ex.getMessage(), ex);

        return buildError(
                HttpStatus.INTERNAL_SERVER_ERROR,
                ErrorCode.INTERNAL_SERVER_ERROR.name(),
                "An unexpected error occurred",
                request,
                requestId,
                null
        );
    }

    private ResponseEntity<ApiResponse<ErrorDetail>> buildError(
            HttpStatus status,
            String errorCode,
            String message,
            HttpServletRequest request,
            String requestId,
            String[] validationErrors) {

        String version = ApiVersionUtil.extractVersion(request);
        String path = request.getRequestURI();

        ErrorDetail detail = ErrorDetail.of(status.value(), errorCode, message, path, version);
        detail.setRequestId(requestId);
        detail.setValidationErrors(validationErrors);

        ApiResponse<ErrorDetail> response = ApiResponse.<ErrorDetail>builder()
                .success(false)
                .code(status.value())
                .message(message)
                .timestamp(detail.getTimestamp())
                .path(path)
                .version(version)
                .data(detail)
                .build();

        return ResponseEntity.status(status).body(response);
    }
}
