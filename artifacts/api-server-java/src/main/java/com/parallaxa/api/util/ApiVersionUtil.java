package com.parallaxa.api.util;

import com.parallaxa.api.dto.ApiVersion;
import jakarta.servlet.http.HttpServletRequest;

/**
 * Utility for extracting and resolving the API version from an HTTP request.
 * Supports URL-based versioning (/api/v1/..., /api/v2/...).
 */
public final class ApiVersionUtil {

    private static final String API_PREFIX = "/api/";

    private ApiVersionUtil() {
    }

    /**
     * Extracts the version path segment (e.g. "v1", "v2") from the request URI.
     * Falls back to {@code v1} if none is found.
     */
    public static String extractVersion(HttpServletRequest request) {
        String uri = request.getRequestURI();
        int prefixIdx = uri.indexOf(API_PREFIX);
        if (prefixIdx < 0) {
            return ApiVersion.V1.getPath();
        }
        String after = uri.substring(prefixIdx + API_PREFIX.length());
        int slashIdx = after.indexOf('/');
        String segment = slashIdx < 0 ? after : after.substring(0, slashIdx);
        return ApiVersion.fromPath(segment).getPath();
    }

    public static String getBasePath(String version) {
        return "/api/" + version;
    }
}
