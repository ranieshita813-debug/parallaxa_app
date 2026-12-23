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

import java.util.Map;

/**
 * v1 Messaging Controller — direct messages and conversations.
 *
 * Endpoints:
 *   GET     /api/v1/messages/conversations — list conversations (auth)
 *   GET     /api/v1/messages/{conversationId} — messages in conversation (auth)
 *   POST    /api/v1/messages/{conversationId} — send message (auth)
 *   GET     /api/v1/messages/start/{userId}   — start/create conversation (auth)
 *   PUT     /api/v1/messages/{messageId}/read — mark as read (auth)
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

        var result = messagingService.listConversations(userDetails.getUsername(), page, size);
        return ok(paginate(ApiResponse.ok(result), page, size, (Long) result.get("total")), request);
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

        var result = messagingService.getMessages(conversationId, userDetails.getUsername(), page, size);
        return ok(paginate(ApiResponse.ok(result), page, size, (Long) result.get("total")), request);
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

        var sent = messagingService.sendMessage(conversationId, userDetails.getUsername(), content);
        return created(sent, request);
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
        return ok(result, request);
    }

    @PutMapping("/{messageId}/read")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ApiResponse<Void>> markAsRead(
            @AuthenticationPrincipal UserDetails userDetails,
            @PathVariable String messageId,
            HttpServletRequest request) {

        if (userDetails == null) {
            throw new ApiException(ErrorCode.UNAUTHORIZED);
        }

        messagingService.markAsRead(messageId, userDetails.getUsername());
        return noContent(request);
    }
}
