package com.parallaxa.api.v1.controller;

import com.parallaxa.api.dto.ApiResponse;
import com.parallaxa.api.dto.ApiVersion;
import com.parallaxa.api.dto.ErrorDetail;
import com.parallaxa.api.dto.PageResponse;
import com.parallaxa.api.exception.ErrorCode;
import com.parallaxa.api.util.ApiVersionUtil;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RequestMapping;

import java.time.Instant;

/**
 * Base controller for all versioned API controllers.
 * Provides consistent response-building helpers and version-aware error handling.
 *
 * <p>All response bodies follow the {@link ApiResponse} envelope so clients
 * can rely on a single shape across every endpoint and version.
 */
@Slf4j
public abstract class BaseApiController {

    private static final String API_PREFIX = "/api/";

    /**
     * Wraps a successful result in {@link ApiResponse} with HTTP 200.
     */
    protected <T> ResponseEntity<ApiResponse<T>> ok(T data, HttpServletRequest request) {
        return ResponseEntity.ok(buildResponse(ApiResponse.ok(data), request));
    }

    protected <T> ResponseEntity<ApiResponse<T>> ok(ApiResponse<T> response, HttpServletRequest request) {
        return ResponseEntity.ok(buildResponse(response, request));
    }

    /**
     * Wraps a created result in {@link ApiResponse} with HTTP 201.
     */
    protected <T> ResponseEntity<ApiResponse<T>> created(T data, HttpServletRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(buildResponse(ApiResponse.created(data), request));
    }

    /**
     * Wraps an accepted result in {@link ApiResponse} with HTTP 202.
     */
    protected <T> ResponseEntity<ApiResponse<T>> accepted(T data, HttpServletRequest request) {
        return ResponseEntity.status(HttpStatus.ACCEPTED)
                .body(buildResponse(ApiResponse.accepted(data), request));
    }

    /**
     * Returns HTTP 204 No Content.
     */
    protected ResponseEntity<ApiResponse<Void>> noContent(HttpServletRequest request) {
        return ResponseEntity.status(HttpStatus.NO_CONTENT)
                .body(buildResponse(ApiResponse.noContent(), request));
    }

    /**
     * Builds an error response from an {@link ErrorCode}.
     */
    protected ResponseEntity<ApiResponse<Void>> error(ErrorCode errorCode,
                                                      HttpServletRequest request,
                                                      Object... arguments) {

        log.warn("API error {}: {} (args={})",
                errorCode.name(), errorCode.getMessage(), (Object) arguments);

        ApiResponse<Void> response = ApiResponse.<Void>error(
                errorCode.getHttpStatus(),
                errorCode.getMessage(),
                request.getRequestURI()
        )
                .version(ApiVersionUtil.extractVersion(request))
                .path(request.getRequestURI());

        return ResponseEntity.status(errorCode.getHttpStatus())
                .body(response);
    }

    /**
     * Builds a generic error response with a custom message.
     */
    protected ResponseEntity<ApiResponse<Void>> error(HttpStatus status,
                                                      String message,
                                                      HttpServletRequest request) {

        ApiResponse<Void> response = ApiResponse.<Void>error(status, message, request.getRequestURI())
                .version(ApiVersionUtil.extractVersion(request))
                .path(request.getRequestURI());

        return ResponseEntity.status(status).body(response);
    }

    /**
     * Adds pagination metadata to an existing response.
     */
    protected <T> ApiResponse<T> paginate(ApiResponse<T> response,
                                          int page, int size,
                                          long totalElements) {

        int totalPages = (int) Math.ceil((double) totalElements / size);
        ApiResponse.Pagination pagination = ApiResponse.Pagination.builder()
                .page(page)
                .size(size)
                .totalElements(totalElements)
                .totalPages(totalPages)
                .hasNext(page < totalPages - 1)
                .hasPrevious(page > 0)
                .build();
        return response.pagination(pagination);
    }

    /**
     * Extracts the API version from the request URI.
     */
    protected String getVersion(HttpServletRequest request) {
        return ApiVersionUtil.extractVersion(request);
    }

    /**
     * Returns true if the request targets a deprecated API version.
     */
    protected boolean isDeprecated(HttpServletRequest request) {
        String version = ApiVersionUtil.extractVersion(request);
        return ApiVersion.V1.getPath().equals(version) && ApiVersion.V1.isDeprecated();
    }

    /**
     * Central response enrichment: version, path, timestamp.
     */
    private <T> ApiResponse<T> buildResponse(ApiResponse<T> response, HttpServletRequest request) {
        return response
                .version(ApiVersionUtil.extractVersion(request))
                .path(request.getRequestURI());
    }

    /**
     * Returns the base path for a given version, e.g. "/api/v1".
     */
    protected String basePath(String version) {
        return API_PREFIX + version;
    }
}
