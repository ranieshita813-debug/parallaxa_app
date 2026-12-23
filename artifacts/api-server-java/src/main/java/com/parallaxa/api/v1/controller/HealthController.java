package com.parallaxa.api.v1.controller;

import com.parallaxa.api.dto.ApiResponse;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.actuate.health.Health;
import org.springframework.boot.actuate.health.HealthAggregator;
import org.springframework.boot.actuate.health.Status;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * v1 Health Controller — health and readiness probes.
 *
 * Endpoints:
 *   GET /api/v1/health          — overall health
 *   GET /api/v1/healthz         — simple liveness check
 */
@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class HealthController extends BaseApiController {

    private final HealthAggregator healthAggregator;

    @GetMapping("/health")
    public ResponseEntity<ApiResponse<Map<String, Object>>> health(HttpServletRequest request) {
        Health health = healthAggregator.aggregate();
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("status", health.getStatus().getCode());
        result.put("version", "1.0.0");
        result.put("timestamp", java.time.Instant.now().toString());
        result.put("details", health.getDetails());
        return ok(result, request);
    }

    @GetMapping("/healthz")
    public ResponseEntity<ApiResponse<Map<String, String>>> healthz(HttpServletRequest request) {
        return ok(Map.of("status", "ok"), request);
    }
}
