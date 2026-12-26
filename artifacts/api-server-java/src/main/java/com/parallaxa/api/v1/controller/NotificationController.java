package com.parallaxa.api.v1.controller;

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
import java.util.List;
import java.util.Map;

/**
 * v1 Notification Controller — notifications and activity feed.
 *
 * Endpoints:
 *   GET     /api/v1/notifications              — list notifications (auth)
 *   PUT     /api/v1/notifications/{id}/read    — mark all as read (auth)
 *   GET     /api/v1/notifications/unread-count — unread count (auth)
 */
@Validated
@RestController
@RequestMapping("/api/v1/notifications")
@RequiredArgsConstructor
public class NotificationController extends BaseApiController {

    private final NotificationService notificationService;

    @GetMapping
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ApiResponse<Map<String, Object>>> listNotifications(
            @AuthenticationPrincipal UserDetails userDetails,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            HttpServletRequest request) {

        if (userDetails == null) {
            throw new ApiException(ErrorCode.UNAUTHORIZED);
        }

        List<Map<String, Object>> notifications = notificationService.getNotifications(userDetails.getUsername(), size);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("notifications", notifications);
        result.put("page", page);
        result.put("size", size);
        result.put("total", (long) notifications.size());
        return ok(paginate(ApiResponse.ok(result), page, size, (long) notifications.size()), request);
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

        // NotificationService marks all notifications for the user as read
        notificationService.markAsRead(userDetails.getUsername());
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

        int count = (int) notificationService.getUnreadCount(userDetails.getUsername());
        return ok(Map.of("unreadCount", count), request);
    }
}
