package com.parallaxa.api.v2.controller;

import com.parallaxa.api.dto.ApiResponse;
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
 *
 * Endpoints:
 *   GET     /api/v2/messages/conversations
 *   GET     /api/v2/messages/{conversationId}
 *   POST    /api/v2/messages/{conversationId}
 *   POST    /api/v2/messages/start/{userId}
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

        List<Map<String, Object>> conversations = messagingService.getConversations(userDetails.getUsername());

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("items", conversations);
        data.put("nextCursor", null);
        data.put("size", size);
        data.put("hasNext", false);
        data.put("totalElements", (long) conversations.size());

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

        Map<String, Object> result = messagingService.getMessages(userDetails.getUsername(), conversationId, cursor, size);

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("items", result.getOrDefault("messages", java.util.List.of()));
        data.put("nextCursor", result.getOrDefault("nextCursor", null));
        data.put("size", size);
        data.put("hasNext", false);
        data.put("totalElements", result.getOrDefault("total", 0L));

        return ok(data, request);
    }

    @PostMapping("/{conversationId}")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ApiResponse<Map<String, Object>>> sendMessage(
            @AuthenticationPrincipal UserDetails userDetails,
            @PathVariable String conversationId,
            @RequestBody Map<String, String> body,
            HttpServletRequest request) {

        if (userDetails == null) {
            throw new ApiException(ErrorCode.UNAUTHORIZED);
        }

        String content = body.get("content");
        if (content == null || content.isBlank()) {
            throw new ApiException(ErrorCode.MISSING_REQUIRED_FIELD, "content");
        }

        var sent = messagingService.sendMessage(userDetails.getUsername(), conversationId, content, null);
        Map<String, Object> sentMap = new LinkedHashMap<>();
        sentMap.put("messageId", sent.getId());
        sentMap.put("conversationId", conversationId);
        sentMap.put("content", content);
        return created(sentMap, request);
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

        if (userDetails.getUsername().equals(userId)) {
            throw new ApiException(ErrorCode.CANNOT_FOLLOW_SELF);
        }

        var result = messagingService.startConversation(userDetails.getUsername(), userId);
        Map<String, Object> convMap = new LinkedHashMap<>();
        convMap.put("conversationId", result.getId());
        return ok(convMap, request);
    }

}
