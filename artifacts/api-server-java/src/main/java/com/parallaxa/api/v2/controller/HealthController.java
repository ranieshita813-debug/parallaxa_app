package com.parallaxa.api.v2.controller;

import com.parallaxa.api.dto.ApiResponse;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.actuate.health.HealthAggregator;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * v2 Health Controller — health and readiness probes.
 *
 * Endpoints:
 *   GET /api/v2/health          — overall health
 *   GET /api/v2/healthz         — simple liveness check
 */
@RestController
@RequestMapping("/api/v2")
@RequiredArgsConstructor
public class HealthController extends BaseV2Controller {

    private final HealthAggregator healthAggregator;

    @GetMapping("/health")
    public ResponseEntity<ApiResponse<Map<String, Object>>> health(HttpServletRequest request) {
        HealthAggregator aggregator = healthAggregator;
        org.springframework.boot.actuate.health.Health health = aggregator.aggregate();
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("status", health.getStatus().getCode());
        result.put("version", "2.0.0");
        result.put("timestamp", Instant.now().toString());
        result.put("details", health.getDetails());
        return ok(result, request);
    }

    @GetMapping("/healthz")
    public ResponseEntity<ApiResponse<Map<String, String>>> healthz(HttpServletRequest request) {
        return ok(Map.of("status", "ok", "version", "2.0.0"), request);
    }
}
