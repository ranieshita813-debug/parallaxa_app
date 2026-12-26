package com.parallaxa.api.v2.controller;

import com.parallaxa.api.dto.ApiResponse;
import com.parallaxa.api.dto.MessageDto;
import com.parallaxa.api.exception.ApiException;
import com.parallaxa.api.exception.ErrorCode;
import com.parallaxa.api.service.MessagingService;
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
 * v2 Messaging Controller — cursor-paginated conversations and messages.
 */
@Validated
@RestController
@RequestMapping("/api/v2/messages")
@RequiredArgsConstructor
public class MessagingController extends BaseV2Controller {

    private final MessagingService messagingService;

    @GetMapping("/conversations")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ApiResponse<Map<String, Object>>> listConversations(
            @AuthenticationPrincipal UserDetails userDetails,
            @RequestParam(required = false) String cursor,
            @RequestParam(defaultValue = "20") int size,
            HttpServletRequest request) {

        if (userDetails == null) {
            throw new ApiException(ErrorCode.UNAUTHORIZED);
        }

        int safeSize = Math.max(1, Math.min(size, 100));
        List<Map<String, Object>> all = messagingService.getConversations(userDetails.getUsername());
        int startIdx = 0;
        if (cursor != null && !cursor.isBlank()) {
            for (int i = 0; i < all.size(); i++) {
                if (cursor.equals(all.get(i).get("id"))) {
                    startIdx = i + 1;
                    break;
                }
            }
        }
        int endIdx = Math.min(startIdx + safeSize, all.size());
        List<Map<String, Object>> items = all.subList(startIdx, endIdx);
        boolean hasNext = endIdx < all.size();
        String nextCursor = hasNext && !items.isEmpty() ? (String) items.get(items.size() - 1).get("id") : null;

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("items", items);
        data.put("nextCursor", nextCursor);
        data.put("size", safeSize);
        data.put("hasNext", hasNext);
        data.put("totalElements", (long) all.size());

        return ok(data, request);
    }

    @GetMapping("/{conversationId}")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getMessages(
            @AuthenticationPrincipal UserDetails userDetails,
            @PathVariable String conversationId,
            @RequestParam(required = false) String cursor,
            @RequestParam(defaultValue = "30") int size,
            HttpServletRequest request) {

        if (userDetails == null) {
            throw new ApiException(ErrorCode.UNAUTHORIZED);
        }

        int safeSize = Math.max(1, Math.min(size, 100));
        Map<String, Object> result = messagingService.getMessages(userDetails.getUsername(), conversationId, cursor, safeSize);

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("items", result.getOrDefault("messages", List.of()));
        data.put("nextCursor", result.get("nextCursor"));
        data.put("size", safeSize);
        data.put("hasNext", result.getOrDefault("hasNext", false));
        data.put("totalElements", result.getOrDefault("total", 0L));

        return ok(data, request);
    }

    @PostMapping("/{conversationId}")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ApiResponse<MessageDto>> sendMessage(
            @AuthenticationPrincipal UserDetails userDetails,
            @PathVariable String conversationId,
            @RequestBody Map<String, String> body,
            HttpServletRequest request) {

        if (userDetails == null) {
            throw new ApiException(ErrorCode.UNAUTHORIZED);
        }

        String content = body != null ? body.get("content") : null;
        String mediaUrl = body != null ? body.get("mediaUrl") : null;
        var sent = messagingService.sendMessage(userDetails.getUsername(), conversationId, content, mediaUrl);
        return created(MessageDto.from(sent), request);
    }

    @PostMapping("/start/{userId}")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ApiResponse<Map<String, Object>>> startConversation(
            @AuthenticationPrincipal UserDetails userDetails,
            @PathVariable String userId,
            HttpServletRequest request) {

        if (userDetails == null) {
            throw new ApiException(ErrorCode.UNAUTHORIZED);
        }

        var result = messagingService.startConversation(userDetails.getUsername(), userId);
        return ok(messagingService.mapConversation(result, userDetails.getUsername()), request);
    }

    @PutMapping("/{messageId}/read")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ApiResponse<MessageDto>> markAsRead(
            @AuthenticationPrincipal UserDetails userDetails,
            @PathVariable String messageId,
            HttpServletRequest request) {

        if (userDetails == null) {
            throw new ApiException(ErrorCode.UNAUTHORIZED);
        }

        return ok(messagingService.markMessageAsRead(userDetails.getUsername(), messageId), request);
    }
}
