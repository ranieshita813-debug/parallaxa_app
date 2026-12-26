package com.parallaxa.api.exception;

import lombok.Getter;
import org.springframework.http.HttpStatus;

/**
 * Base checked/unchecked exception for all API-level business errors.
 * Carries an {@link ErrorCode} and optional parameters for i18n-friendly messages.
 */
@Getter
public class ApiException extends RuntimeException {

    private final ErrorCode errorCode;
    private final Object[] arguments;

    public ApiException(ErrorCode errorCode, Object... arguments) {
        super(formatMessage(errorCode.getMessage(), arguments));
        this.errorCode = errorCode;
        this.arguments = arguments;
    }

    public ApiException(String message, ErrorCode errorCode, Object... arguments) {
        super(message);
        this.errorCode = errorCode;
        this.arguments = arguments;
    }

    private static String formatMessage(String template, Object... arguments) {
        if (arguments == null || arguments.length == 0) {
            return template;
        }
        try {
            return java.text.MessageFormat.format(template, arguments);
        } catch (IllegalArgumentException e) {
            return template;
        }
    }

    public HttpStatus getHttpStatus() {
        return errorCode.getHttpStatus();
    }

    public String getErrorCode() {
        return errorCode.name();
    }
}
