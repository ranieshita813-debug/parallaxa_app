package com.parallaxa.api.dto;

/**
 * Supported API versions.
 *
 * Versioning strategy: URL-based versioning (/api/v1/, /api/v2/).
 * Each major version is maintained with a deprecation/sunset policy communicated
 * via {@code Deprecation} and {@code Sunset} response headers.
 */
public enum ApiVersion {
    V1("v1", "1.0", false, null),
    V2("v2", "2.0", false, null);

    private final String path;
    private final String version;
    private final boolean deprecated;
    private final String sunsetDate; // ISO-8601 date when version is retired

    ApiVersion(String path, String version, boolean deprecated, String sunsetDate) {
        this.path = path;
        this.version = version;
        this.deprecated = deprecated;
        this.sunsetDate = sunsetDate;
    }

    public String getPath() {
        return path;
    }

    public String getVersion() {
        return version;
    }

    public boolean isDeprecated() {
        return deprecated;
    }

    public String getSunsetDate() {
        return sunsetDate;
    }

    public static ApiVersion fromPath(String path) {
        for (ApiVersion version : values()) {
            if (version.getPath().equalsIgnoreCase(path)) {
                return version;
            }
        }
        return V1; // default fallback
    }
}
