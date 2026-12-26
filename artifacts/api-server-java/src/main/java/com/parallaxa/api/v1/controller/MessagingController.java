package com.parallaxa.api.v1.controller;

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
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * v1 Messaging Controller — direct messages and conversations.
 *
 * Endpoints:
 *   GET     /api/v1/messages/conversations — list conversations (auth)
 *   GET     /api/v1/messages/{conversationId} — messages in conversation (auth)
 *   POST    /api/v1/messages/{conversationId} — send message (auth)
 *   POST    /api/v1/messages/start/{userId}   — start/create conversation (auth)
 */
@Validated
@RestController
@RequestMapping("/api/v1/messages")
@RequiredArgsConstructor
public class MessagingController extends BaseApiController {

    private final MessagingService messagingService;

    @GetMapping("/conversations")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ApiResponse<Map<String, Object>>> listConversations(
            @AuthenticationPrincipal UserDetails userDetails,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            HttpServletRequest request) {

        if (userDetails == null) {
            throw new ApiException(ErrorCode.UNAUTHORIZED);
        }

        List<Map<String, Object>> conversations = messagingService.getConversations(userDetails.getUsername());
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("conversations", conversations);
        result.put("page", page);
        result.put("size", size);
        result.put("total", (long) conversations.size());
        return ok(paginate(ApiResponse.ok(result), page, size, (long) conversations.size()), request);
    }

    @GetMapping("/{conversationId}")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getMessages(
            @AuthenticationPrincipal UserDetails userDetails,
            @PathVariable String conversationId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "50") int size,
            HttpServletRequest request) {

        if (userDetails == null) {
            throw new ApiException(ErrorCode.UNAUTHORIZED);
        }

        Map<String, Object> result = messagingService.getMessages(userDetails.getUsername(), conversationId, null, size);
        return ok(ApiResponse.ok(result), request);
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
