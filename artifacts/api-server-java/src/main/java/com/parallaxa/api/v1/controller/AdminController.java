package com.parallaxa.api.v1.controller;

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
 * v1 Admin Controller — administrative operations (ADMIN role required).
 *
 * Endpoints:
 *   GET     /api/v1/admin/users           — list users (admin)
 *   GET     /api/v1/admin/users/{userId}  — user detail (admin)
 *   PUT     /api/v1/admin/users/{userId}  — update user (admin)
 *   DELETE  /api/v1/admin/users/{userId}  — delete/freeze user (admin)
 *   GET     /api/v1/admin/stats           — platform stats (admin)
 */
@Validated
@RestController
@RequestMapping("/api/v1/admin")
@RequiredArgsConstructor
public class AdminController extends BaseApiController {

    private final UserService userService;

    @GetMapping("/users")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<Map<String, Object>>> listUsers(
            @AuthenticationPrincipal UserDetails userDetails,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "50") int size,
            HttpServletRequest request) {

        if (userDetails == null) {
            throw new ApiException(ErrorCode.UNAUTHORIZED);
        }

        // TODO: wire up paginated user list from UserRepository
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("users", java.util.List.of());
        result.put("page", page);
        result.put("size", size);
        result.put("total", 0);
        return ok(result, request);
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

        // TODO: wire up admin user detail view
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("userId", userId);
        return ok(result, request);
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

        // TODO: wire up admin user update
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("userId", userId);
        result.put("updated", true);
        return ok(result, request);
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

        // TODO: wire up admin user deletion/freeze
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

        // TODO: wire up real platform stats
        Map<String, Object> stats = new LinkedHashMap<>();
        stats.put("totalUsers", 0);
        stats.put("totalPosts", 0);
        stats.put("totalConversations", 0);
        stats.put("uptime", System.currentTimeMillis());
        return ok(stats, request);
    }
}
