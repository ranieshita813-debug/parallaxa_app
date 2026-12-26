package com.parallaxa.api.v1.controller;

import com.parallaxa.api.dto.ApiResponse;
import com.parallaxa.api.dto.PostDto;
import com.parallaxa.api.dto.UserDto;
import com.parallaxa.api.dto.UserSummaryDto;
import com.parallaxa.api.exception.ApiException;
import com.parallaxa.api.exception.ErrorCode;
import com.parallaxa.api.service.PostService;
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
import java.util.List;
import java.util.Map;

/**
 * v1 User Controller — profiles, follow graph, and account settings.
 */
@Validated
@RestController
@RequestMapping("/api/v1/users")
@RequiredArgsConstructor
public class UserController extends BaseApiController {

    private final UserService userService;
    private final PostService postService;

    @GetMapping("/{userId}")
    public ResponseEntity<ApiResponse<UserDto>> getUser(
            @PathVariable String userId,
            @AuthenticationPrincipal UserDetails userDetails,
            HttpServletRequest request) {

        String id = "me".equals(userId) && userDetails != null ? userDetails.getUsername() : userId;
        UserDto userDto = userService.getUser(id);
        return ok(userDto, request);
    }

    @GetMapping("/me")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ApiResponse<UserDto>> getMe(
            @AuthenticationPrincipal UserDetails userDetails,
            HttpServletRequest request) {

        if (userDetails == null) {
            throw new ApiException(ErrorCode.UNAUTHORIZED);
        }

        UserDto userDto = userService.getUser(userDetails.getUsername());
        return ok(userDto, request);
    }

    @PutMapping("/me")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ApiResponse<UserDto>> updateProfile(
            @AuthenticationPrincipal UserDetails userDetails,
            @RequestBody Map<String, Object> updates,
            HttpServletRequest request) {

        if (userDetails == null) {
            throw new ApiException(ErrorCode.UNAUTHORIZED);
        }

        UserDto updated = userService.updateProfile(userDetails.getUsername(), updates);
        return ok(updated, request);
    }

    @PostMapping("/{userId}/follow")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ApiResponse<Map<String, Object>>> followUser(
            @AuthenticationPrincipal UserDetails userDetails,
            @PathVariable String userId,
            HttpServletRequest request) {

        if (userDetails == null) {
            throw new ApiException(ErrorCode.UNAUTHORIZED);
        }

        if (userDetails.getUsername().equals(userId)) {
            throw new ApiException(ErrorCode.CANNOT_FOLLOW_SELF);
        }

        var result = userService.followUser(userDetails.getUsername(), userId);
        return ok(result.getData(), request);
    }

    @DeleteMapping("/{userId}/follow")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ApiResponse<Map<String, Object>>> unfollowUser(
            @AuthenticationPrincipal UserDetails userDetails,
            @PathVariable String userId,
            HttpServletRequest request) {

        if (userDetails == null) {
            throw new ApiException(ErrorCode.UNAUTHORIZED);
        }

        var result = userService.unfollowUser(userDetails.getUsername(), userId);
        return ok(result.getData(), request);
    }

    @GetMapping("/{userId}/followers")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getFollowers(
            @PathVariable String userId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @AuthenticationPrincipal UserDetails userDetails,
            HttpServletRequest request) {

        int safeSize = Math.max(1, Math.min(size, 100));
        int safePage = Math.max(0, page);
        String viewerId = userDetails != null ? userDetails.getUsername() : null;
        List<UserSummaryDto> all = userService.getFollowers(userId, viewerId);
        int from = Math.min(safePage * safeSize, all.size());
        int to = Math.min(from + safeSize, all.size());
        List<UserSummaryDto> slice = all.subList(from, to);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("userId", userId);
        result.put("followers", slice);
        result.put("page", safePage);
        result.put("size", safeSize);
        result.put("total", all.size());
        return ok(paginate(ApiResponse.ok(result), safePage, safeSize, all.size()), request);
    }

    @GetMapping("/{userId}/following")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getFollowing(
            @PathVariable String userId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @AuthenticationPrincipal UserDetails userDetails,
            HttpServletRequest request) {

        int safeSize = Math.max(1, Math.min(size, 100));
        int safePage = Math.max(0, page);
        String viewerId = userDetails != null ? userDetails.getUsername() : null;
        List<UserSummaryDto> all = userService.getFollowing(userId, viewerId);
        int from = Math.min(safePage * safeSize, all.size());
        int to = Math.min(from + safeSize, all.size());
        List<UserSummaryDto> slice = all.subList(from, to);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("userId", userId);
        result.put("following", slice);
        result.put("page", safePage);
        result.put("size", safeSize);
        result.put("total", all.size());
        return ok(paginate(ApiResponse.ok(result), safePage, safeSize, all.size()), request);
    }

    @GetMapping("/{userId}/posts")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getUserPosts(
            @PathVariable String userId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @AuthenticationPrincipal UserDetails userDetails,
            HttpServletRequest request) {

        int safeSize = Math.max(1, Math.min(size, 100));
        int safePage = Math.max(0, page);
        String viewerId = userDetails != null ? userDetails.getUsername() : null;
        List<PostDto> all = postService.getUserPosts(viewerId, userId).getPosts();
        int from = Math.min(safePage * safeSize, all.size());
        int to = Math.min(from + safeSize, all.size());
        List<PostDto> slice = all.subList(from, to);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("posts", slice);
        result.put("page", safePage);
        result.put("size", safeSize);
        result.put("total", (long) all.size());
        return ok(paginate(ApiResponse.ok(result), safePage, safeSize, all.size()), request);
    }
}
