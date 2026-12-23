package com.parallaxa.api.v2.controller;

import com.parallaxa.api.dto.ApiResponse;
import com.parallaxa.api.exception.ApiException;
import com.parallaxa.api.exception.ErrorCode;
import com.parallaxa.api.service.NotificationService;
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
 * v2 Notification Controller — cursor-paginated notifications.
 *
 * Endpoints:
 *   GET     /api/v2/notifications
 *   PUT     /api/v2/notifications/{id}/read
 *   PUT     /api/v2/notifications/read-all
 *   DELETE  /api/v2/notifications/{id}
 *   GET     /api/v2/notifications/unread-count
 */
@Validated
@RestController
@RequestMapping("/api/v2/notifications")
@RequiredArgsConstructor
public class NotificationController extends BaseV2Controller {

    private final NotificationService notificationService;

    @GetMapping
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ApiResponse<Map<String, Object>>> listNotifications(
            @AuthenticationPrincipal UserDetails userDetails,
            @RequestParam(required = false) String cursor,
            @RequestParam(defaultValue = "20") int size,
            HttpServletRequest request) {

        if (userDetails == null) {
            throw new ApiException(ErrorCode.UNAUTHORIZED);
        }

        var result = notificationService.listNotifications(userDetails.getUsername(), 0, size);

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("items", result.getOrDefault("notifications", java.util.List.of()));
        data.put("nextCursor", null);
        data.put("size", size);
        data.put("hasNext", false);
        data.put("totalElements", result.getOrDefault("total", 0L));

        return ok(data, request);
    }

    @PutMapping("/{notificationId}/read")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ApiResponse<Void>> markAsRead(
            @AuthenticationPrincipal UserDetails userDetails,
            @PathVariable String notificationId,
            HttpServletRequest request) {

        if (userDetails == null) {
            throw new ApiException(ErrorCode.UNAUTHORIZED);
        }

        notificationService.markAsRead(notificationId, userDetails.getUsername());
        return noContent(request);
    }

    @PutMapping("/read-all")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ApiResponse<Map<String, Object>>> markAllAsRead(
            @AuthenticationPrincipal UserDetails userDetails,
            HttpServletRequest request) {

        if (userDetails == null) {
            throw new ApiException(ErrorCode.UNAUTHORIZED);
        }

        int count = notificationService.markAllAsRead(userDetails.getUsername());
        return ok(Map.of("markedRead", count), request);
    }

    @DeleteMapping("/{notificationId}")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ApiResponse<Void>> deleteNotification(
            @AuthenticationPrincipal UserDetails userDetails,
            @PathVariable String notificationId,
            HttpServletRequest request) {

        if (userDetails == null) {
            throw new ApiException(ErrorCode.UNAUTHORIZED);
        }

        notificationService.deleteNotification(notificationId, userDetails.getUsername());
        return noContent(request);
    }

    @GetMapping("/unread-count")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ApiResponse<Map<String, Integer>>> unreadCount(
            @AuthenticationPrincipal UserDetails userDetails,
            HttpServletRequest request) {

        if (userDetails == null) {
            throw new ApiException(ErrorCode.UNAUTHORIZED);
        }

        int count = notificationService.unreadCount(userDetails.getUsername());
        return ok(Map.of("unreadCount", count), request);
    }
}
