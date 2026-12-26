package com.parallaxa.api.controller;

import com.parallaxa.api.exception.ApiException;
import com.parallaxa.api.exception.ErrorCode;
import com.parallaxa.api.service.StoryService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/stories")
@RequiredArgsConstructor
public class StoryController {
    private final StoryService storyService;

    @GetMapping
    public ResponseEntity<List<Map<String, Object>>> getStories(@AuthenticationPrincipal UserDetails userDetails) {
        if (userDetails == null) {
            throw new ApiException(ErrorCode.UNAUTHORIZED);
        }
        return ResponseEntity.ok(storyService.getStories(userDetails.getUsername()));
    }

    @PostMapping("/{storyId}/view")
    public ResponseEntity<Void> viewStory(@PathVariable String storyId) {
        storyService.viewStory(storyId);
        return ResponseEntity.noContent().build();
    }

    @PostMapping
    public ResponseEntity<Map<String, Object>> createStory(
            @AuthenticationPrincipal UserDetails userDetails,
            @RequestBody Map<String, Object> body
    ) {
        if (userDetails == null) {
            throw new ApiException(ErrorCode.UNAUTHORIZED);
        }

        String mediaUrl = body.get("mediaUrl") instanceof String s ? s : null;
        String mediaType = body.get("mediaType") instanceof String s ? s : null;
        int duration = body.get("duration") instanceof Number n ? n.intValue() : 5;

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(storyService.createStory(userDetails.getUsername(), mediaUrl, mediaType, duration));
    }
}
