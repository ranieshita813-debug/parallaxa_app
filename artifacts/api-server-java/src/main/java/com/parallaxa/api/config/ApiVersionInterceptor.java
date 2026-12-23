package com.parallaxa.api.config;

import com.parallaxa.api.dto.ApiVersion;
import com.parallaxa.api.util.ApiVersionUtil;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Interceptor that injects API versioning headers on every response:
 * - {@code API-Version}: the resolved version (v1, v2, ...)
 * - {@code Deprecation}: true when the version is deprecated
 * - {@code Sunset}: ISO-8601 date when the version will be retired
 *
 * This gives clients explicit, machine-readable signals about version lifecycle
 * so they can plan migrations before a version is retired.
 */
@Slf4j
@Component
public class ApiVersionInterceptor implements HandlerInterceptor, WebMvcConfigurer {

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        String version = ApiVersionUtil.extractVersion(request);
        response.setHeader("API-Version", version);

        ApiVersion apiVersion = ApiVersion.fromPath(version);
        if (apiVersion.isDeprecated()) {
            response.setHeader("Deprecation", "true");
            if (apiVersion.getSunsetDate() != null) {
                response.setHeader("Sunset", apiVersion.getSunsetDate());
            }
            log.debug("Deprecated API version {} used on {}", version, request.getRequestURI());
        }
        return true;
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(this)
                .addPathPatterns("/api/**");
    }
}
