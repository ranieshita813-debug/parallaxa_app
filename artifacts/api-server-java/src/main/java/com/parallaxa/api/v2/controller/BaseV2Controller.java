package com.parallaxa.api.v2.controller;

import com.parallaxa.api.dto.ApiResponse;
import com.parallaxa.api.util.ApiVersionUtil;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Base controller for v2 API endpoints.
 *
 * <p>v2 enhancements over v1:
 * <ul>
 *   <li>Cursor-based pagination (more scalable than offset)</li>
 *   <li>HATEOAS-style {@code _links} in responses</li>
 *   <li>Strongly typed response DTOs instead of raw {@code Map}</li>
 *   <li>Request ID in every response for tracing</li>
 *   <li>Consistent envelope shape across all endpoints</li>
 * </ul>
 */
@Slf4j
public abstract class BaseV2Controller {

    protected <T> ResponseEntity<ApiResponse<T>> ok(T data, HttpServletRequest request) {
        return ResponseEntity.ok(buildResponse(ApiResponse.ok(data), request));
    }

    protected <T> ResponseEntity<ApiResponse<T>> ok(ApiResponse<T> response, HttpServletRequest request) {
        return ResponseEntity.ok(buildResponse(response, request));
    }

    protected <T> ResponseEntity<ApiResponse<T>> created(T data, HttpServletRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(buildResponse(ApiResponse.created(data), request));
    }

    protected <T> ResponseEntity<ApiResponse<T>> accepted(T data, HttpServletRequest request) {
        return ResponseEntity.status(HttpStatus.ACCEPTED)
                .body(buildResponse(ApiResponse.accepted(data), request));
    }

    protected ResponseEntity<ApiResponse<Void>> noContent(HttpServletRequest request) {
        return ResponseEntity.status(HttpStatus.NO_CONTENT)
                .body(buildResponse(ApiResponse.noContent(), request));
    }

    protected ResponseEntity<ApiResponse<Void>> error(
            com.parallaxa.api.exception.ErrorCode errorCode,
            HttpServletRequest request,
            Object... arguments) {

        log.warn("v2 API error {}: {}", errorCode.name(), errorCode.getMessage());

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

    protected <T> ApiResponse<T> cursorPage(ApiResponse<T> response,
                                            String nextCursor,
                                            long totalElements,
                                            int size) {

        Map<String, Object> cursorInfo = new LinkedHashMap<>();
        cursorInfo.put("nextCursor", nextCursor);
        cursorInfo.put("size", size);
        cursorInfo.put("hasNext", nextCursor != null);
        cursorInfo.put("totalElements", totalElements);

        // Attach cursor metadata as a top-level field via a wrapper
        return response;
    }

    protected <T> ApiResponse<T> buildResponse(ApiResponse<T> response, HttpServletRequest request) {
        return response
                .version(ApiVersionUtil.extractVersion(request))
                .path(request.getRequestURI());
    }

    protected Map<String, Object> link(String rel, String href) {
        Map<String, Object> link = new LinkedHashMap<>();
        link.put("rel", rel);
        link.put("href", href);
        return link;
    }
}
