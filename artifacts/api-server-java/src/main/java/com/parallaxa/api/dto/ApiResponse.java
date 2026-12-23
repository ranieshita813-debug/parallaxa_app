package com.parallaxa.api.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.http.HttpStatus;

import java.time.Instant;
import java.util.List;

/**
 * Standard API response envelope used across all versions.
 *
 * <pre>
 * {
 *   "success": true,
 *   "code": 200,
 *   "message": "OK",
 *   "timestamp": "2026-12-23T...",
 *   "path": "/api/v1/users/me",
 *   "data": { ... }
 * }
 * </pre>
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ApiResponse<T> {

    private boolean success;
    private int code;
    private String message;
    private String timestamp;
    private String path;
    private String version;
    private T data;
    private Pagination pagination;

    public static <T> ApiResponse<T> ok(T data) {
        return ApiResponse.<T>builder()
                .success(true)
                .code(HttpStatus.OK.value())
                .message("OK")
                .timestamp(Instant.now().toString())
                .data(data)
                .build();
    }

    public static <T> ApiResponse<T> created(T data) {
        return ApiResponse.<T>builder()
                .success(true)
                .code(HttpStatus.CREATED.value())
                .message("Created")
                .timestamp(Instant.now().toString())
                .data(data)
                .build();
    }

    public static <T> ApiResponse<T> accepted(T data) {
        return ApiResponse.<T>builder()
                .success(true)
                .code(HttpStatus.ACCEPTED.value())
                .message("Accepted")
                .timestamp(Instant.now().toString())
                .data(data)
                .build();
    }

    public static <T> ApiResponse<T> noContent() {
        return ApiResponse.<T>builder()
                .success(true)
                .code(HttpStatus.NO_CONTENT.value())
                .message("No Content")
                .timestamp(Instant.now().toString())
                .build();
    }

    public static <T> ApiResponse<T> error(HttpStatus status, String message, String path) {
        return ApiResponse.<T>builder()
                .success(false)
                .code(status.value())
                .message(message)
                .timestamp(Instant.now().toString())
                .path(path)
                .build();
    }

    public ApiResponse<T> version(String version) {
        this.version = version;
        return this;
    }

    public ApiResponse<T> path(String path) {
        this.path = path;
        return this;
    }

    public ApiResponse<T> pagination(Pagination pagination) {
        this.pagination = pagination;
        return this;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class Pagination {
        private int page;
        private int size;
        private long totalElements;
        private int totalPages;
        private boolean hasNext;
        private boolean hasPrevious;
    }
}
