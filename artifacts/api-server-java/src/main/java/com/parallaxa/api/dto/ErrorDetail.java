package com.parallaxa.api.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

/**
 * Standard error detail returned inside {@link ApiResponse} when an error occurs.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ErrorDetail {

    private String timestamp;
    private int status;
    private String error;
    private String message;
    private String path;
    private String version;
    private String requestId;
    private String[] validationErrors;

    public static ErrorDetail of(int status, String error, String message, String path, String version) {
        return ErrorDetail.builder()
                .timestamp(Instant.now().toString())
                .status(status)
                .error(error)
                .message(message)
                .path(path)
                .version(version)
                .build();
    }
}
