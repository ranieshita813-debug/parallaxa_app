package com.parallaxa.api.v2.controller;

import com.parallaxa.api.dto.ApiResponse;
import com.parallaxa.api.exception.ApiException;
import com.parallaxa.api.exception.ErrorCode;
import com.parallaxa.api.service.UserService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * v2 Admin Controller — administrative operations (ADMIN role required).
 *
 * Endpoints:
 *   GET     /api/v2/admin/users
 *   GET     /api/v2/admin/users/{userId}
 *   PUT     /api/v2/admin/users/{userId}
 *   DELETE  /api/v2/admin/users/{userId}
 *   GET     /api/v2/admin/stats
 */
@Validated
@RestController
@RequestMapping("/api/v2/admin")
@RequiredArgsConstructor
public class AdminController extends BaseV2Controller {

    private final UserService userService;

    @GetMapping("/users")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<Map<String, Object>>> listUsers(
            @AuthenticationPrincipal UserDetails userDetails,
            @RequestParam(required = false) String cursor,
            @RequestParam(defaultValue = "50") int size,
            HttpServletRequest request) {

        if (userDetails == null) {
            throw new ApiException(ErrorCode.UNAUTHORIZED);
        }

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("items", java.util.List.of());
        data.put("nextCursor", null);
        data.put("size", size);
        data.put("hasNext", false);
        data.put("totalElements", 0L);

        return ok(data, request);
    }

    @GetMapping("/users/{userId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getUser(
            @AuthenticationPrincipal UserDetails userDetails,
            @PathVariable String userId,
            HttpServletRequest request) {

        if (userDetails == null) {
            throw new ApiException(ErrorCode.UNAUTHORIZED);
        }

        return ok(Map.of("userId", userId), request);
    }

    @PutMapping("/users/{userId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<Map<String, Object>>> updateUser(
            @AuthenticationPrincipal UserDetails userDetails,
            @PathVariable String userId,
            @RequestBody Map<String, Object> updates,
            HttpServletRequest request) {

        if (userDetails == null) {
            throw new ApiException(ErrorCode.UNAUTHORIZED);
        }

        return ok(Map.of("userId", userId, "updated", true), request);
    }

    @DeleteMapping("/users/{userId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<Void>> deleteUser(
            @AuthenticationPrincipal UserDetails userDetails,
            @PathVariable String userId,
            HttpServletRequest request) {

        if (userDetails == null) {
            throw new ApiException(ErrorCode.UNAUTHORIZED);
        }

        return noContent(request);
    }

    @GetMapping("/stats")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getStats(
            @AuthenticationPrincipal UserDetails userDetails,
            HttpServletRequest request) {

        if (userDetails == null) {
            throw new ApiException(ErrorCode.UNAUTHORIZED);
        }

        Map<String, Object> stats = new LinkedHashMap<>();
        stats.put("totalUsers", 0);
        stats.put("totalPosts", 0);
        stats.put("totalStories", 0);
        stats.put("uptime", System.currentTimeMillis());

        return ok(stats, request);
    }
}
