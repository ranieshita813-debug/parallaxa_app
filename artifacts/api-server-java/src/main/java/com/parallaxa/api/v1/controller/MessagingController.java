package com.parallaxa.api.v1.controller;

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
 * v1 Messaging Controller — direct messages and conversations.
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

        int safePage = Math.max(0, page);
        int safeSize = Math.max(1, Math.min(size, 100));
        List<Map<String, Object>> conversations = messagingService.getConversations(userDetails.getUsername());
        int from = Math.min(safePage * safeSize, conversations.size());
        int to = Math.min(from + safeSize, conversations.size());
        List<Map<String, Object>> slice = conversations.subList(from, to);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("conversations", slice);
        result.put("page", safePage);
        result.put("size", safeSize);
        result.put("total", (long) conversations.size());
        return ok(paginate(ApiResponse.ok(result), safePage, safeSize, conversations.size()), request);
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
