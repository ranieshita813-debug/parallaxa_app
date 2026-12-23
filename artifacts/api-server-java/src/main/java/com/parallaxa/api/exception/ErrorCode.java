package com.parallaxa.api.exception;

import lombok.Getter;
import org.springframework.http.HttpStatus;

/**
 * Central registry of all API error codes with their HTTP status and default message.
 * Adding a new error: assign a unique code, HTTP status, and user-facing message.
 */
@Getter
public enum ErrorCode {

    // ---- General ----
    INTERNAL_SERVER_ERROR(HttpStatus.INTERNAL_SERVER_ERROR, "INTERNAL_SERVER_ERROR", "An unexpected error occurred."),
    NOT_IMPLEMENTED(HttpStatus.NOT_IMPLEMENTED, "NOT_IMPLEMENTED", "This endpoint is not implemented."),

    // ---- Validation ----
    VALIDATION_FAILED(HttpStatus.BAD_REQUEST, "VALIDATION_FAILED", "Request validation failed."),
    MISSING_REQUIRED_FIELD(HttpStatus.BAD_REQUEST, "MISSING_REQUIRED_FIELD", "Required field '{0}' is missing."),
    INVALID_FIELD_VALUE(HttpStatus.BAD_REQUEST, "INVALID_FIELD_VALUE", "Invalid value for field '{0}'."),

    // ---- Authentication ----
    UNAUTHORIZED(HttpStatus.UNAUTHORIZED, "UNAUTHORIZED", "Authentication required."),
    INVALID_CREDENTIALS(HttpStatus.UNAUTHORIZED, "INVALID_CREDENTIALS", "Invalid credentials."),
    TOKEN_EXPIRED(HttpStatus.UNAUTHORIZED, "TOKEN_EXPIRED", "Token has expired."),
    TOKEN_INVALID(HttpStatus.UNAUTHORIZED, "TOKEN_INVALID", "Token is invalid."),

    // ---- Authorization ----
    FORBIDDEN(HttpStatus.FORBIDDEN, "FORBIDDEN", "You do not have permission to perform this action."),
    INSUFFICIENT_SCOPE(HttpStatus.FORBIDDEN, "INSUFFICIENT_SCOPE", "Insufficient scope for this operation."),

    // ---- Resources ----
    RESOURCE_NOT_FOUND(HttpStatus.NOT_FOUND, "RESOURCE_NOT_FOUND", "The requested resource '{0}' was not found."),
    RESOURCE_ALREADY_EXISTS(HttpStatus.CONFLICT, "RESOURCE_ALREADY_EXISTS", "Resource '{0}' already exists."),
    RESOURCE_CONFLICT(HttpStatus.CONFLICT, "RESOURCE_CONFLICT", "Resource conflict: {0}"),

    // ---- User ----
    USER_NOT_FOUND(HttpStatus.NOT_FOUND, "USER_NOT_FOUND", "User '{0}' not found."),
    USERNAME_TAKEN(HttpStatus.CONFLICT, "USERNAME_TAKEN", "Username '{0}' is already taken."),
    EMAIL_TAKEN(HttpStatus.CONFLICT, "EMAIL_TAKEN", "Email '{0}' is already registered."),
    INVALID_PASSWORD(HttpStatus.BAD_REQUEST, "INVALID_PASSWORD", "Invalid password."),
    ACCOUNT_DISABLED(HttpStatus.FORBIDDEN, "ACCOUNT_DISABLED", "Account is disabled."),

    // ---- Post ----
    POST_NOT_FOUND(HttpStatus.NOT_FOUND, "POST_NOT_FOUND", "Post '{0}' not found."),
    POST_NOT_OWNED(HttpStatus.FORBIDDEN, "POST_NOT_OWNED", "You do not own this post."),

    // ---- Follow ----
    ALREADY_FOLLOWING(HttpStatus.CONFLICT, "ALREADY_FOLLOWING", "You are already following user '{0}'."),
    NOT_FOLLOWING(HttpStatus.CONFLICT, "NOT_FOLLOWING", "You are not following user '{0}'."),
    CANNOT_FOLLOW_SELF(HttpStatus.BAD_REQUEST, "CANNOT_FOLLOW_SELF", "You cannot follow yourself."),

    // ---- Rate Limiting ----
    RATE_LIMIT_EXCEEDED(HttpStatus.TOO_MANY_REQUESTS, "RATE_LIMIT_EXCEEDED", "Too many requests. Please try again later."),

    // ---- File Upload ----
    FILE_TOO_LARGE(HttpStatus.BAD_REQUEST, "FILE_TOO_LARGE", "File exceeds the maximum allowed size."),
    INVALID_FILE_TYPE(HttpStatus.BAD_REQUEST, "INVALID_FILE_TYPE", "Unsupported file type."),
    UPLOAD_FAILED(HttpStatus.INTERNAL_SERVER_ERROR, "UPLOAD_FAILED", "File upload failed."),

    // ---- Versioning ----
    API_VERSION_DEPRECATED(HttpStatus.OK, "API_VERSION_DEPRECATED", "This API version is deprecated. Please migrate to a newer version."),
    API_VERSION_NOT_FOUND(HttpStatus.NOT_FOUND, "API_VERSION_NOT_FOUND", "API version '{0}' is not supported.");

    private final HttpStatus httpStatus;
    private final String code;
    private final String message;

    ErrorCode(HttpStatus httpStatus, String code, String message) {
        this.httpStatus = httpStatus;
        this.code = code;
        this.message = message;
    }
}
