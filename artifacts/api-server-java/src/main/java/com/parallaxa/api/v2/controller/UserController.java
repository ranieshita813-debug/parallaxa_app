package com.parallaxa.api.v2.controller;

import com.parallaxa.api.dto.ApiResponse;
import com.parallaxa.api.dto.UserDto;
import com.parallaxa.api.exception.ApiException;
import com.parallaxa.api.exception.ErrorCode;
import com.parallaxa.api.service.UserService;
import com.parallaxa.api.v2.dto.V2UserDto;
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
 * v2 User Controller — profiles with V2UserDto and HATEOAS links.
 *
 * Endpoints:
 *   GET    /api/v2/users/{userId}           — get user profile (public)
 *   GET    /api/v2/users/me                 — current user (auth)
 *   PUT    /api/v2/users/me                 — update profile (auth)
 *   POST   /api/v2/users/{userId}/follow    — follow user (auth)
 *   DELETE /api/v2/users/{userId}/follow    — unfollow user (auth)
 *   GET    /api/v2/users/{userId}/followers — cursor-paginated followers (public)
 *   GET    /api/v2/users/{userId}/following — cursor-paginated following (public)
 */
@Validated
@RestController
@RequestMapping("/api/v2/users")
@RequiredArgsConstructor
public class UserController extends BaseV2Controller {

    private final UserService userService;

    @GetMapping("/{userId}")
    public ResponseEntity<ApiResponse<V2UserDto>> getUser(
            @PathVariable String userId,
            HttpServletRequest request) {

        UserDto userDto = userService.getUser(userId);

        V2UserDto v2 = V2UserDto.builder()
                .id(userDto.getId())
                .username(userDto.getUsername())
                .displayName(userDto.getDisplayName())
                .bio(userDto.getBio())
                .avatarUrl(userDto.getAvatarUrl())
                .website(userDto.getWebsite())
                .isVerified(userDto.isVerified())
                .isPrivate(userDto.isPrivate())
                .followersCount(userDto.getFollowersCount())
                .followingCount(userDto.getFollowingCount())
                .postsCount(userDto.getPostsCount())
                .createdAt(userDto.getCreatedAt() != null
                        ? userDto.getCreatedAt().atZone(java.time.ZoneId.systemDefault()).toInstant()
                        : null)
                .updatedAt(userDto.getUpdatedAt() != null
                        ? userDto.getUpdatedAt().atZone(java.time.ZoneId.systemDefault()).toInstant()
                        : null)
                ._links(buildUserLinks(userId))
                .build();

        return ok(v2, request);
    }

    @GetMapping("/me")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ApiResponse<V2UserDto>> getMe(
            @AuthenticationPrincipal UserDetails userDetails,
            HttpServletRequest request) {

        if (userDetails == null) {
            throw new ApiException(ErrorCode.UNAUTHORIZED);
        }

        UserDto userDto = userService.getUser(userDetails.getUsername());

        V2UserDto v2 = V2UserDto.builder()
                .id(userDto.getId())
                .username(userDto.getUsername())
                .displayName(userDto.getDisplayName())
                .bio(userDto.getBio())
                .avatarUrl(userDto.getAvatarUrl())
                .website(userDto.getWebsite())
                .isVerified(userDto.isVerified())
                .isPrivate(userDto.isPrivate())
                .followersCount(userDto.getFollowersCount())
                .followingCount(userDto.getFollowingCount())
                .postsCount(userDto.getPostsCount())
                .createdAt(userDto.getCreatedAt() != null
                        ? userDto.getCreatedAt().atZone(java.time.ZoneId.systemDefault()).toInstant()
                        : null)
                .updatedAt(userDto.getUpdatedAt() != null
                        ? userDto.getUpdatedAt().atZone(java.time.ZoneId.systemDefault()).toInstant()
                        : null)
                ._links(buildUserLinks(userDto.getId()))
                .build();

        return ok(v2, request);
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
        return created(result.getData(), request);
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
            @RequestParam(required = false) String cursor,
            @RequestParam(defaultValue = "20") int size,
            HttpServletRequest request) {

        // Cursor-based pagination placeholder
        var result = new LinkedHashMap<String, Object>();
        result.put("userId", userId);
        result.put("followers", java.util.List.of());
        result.put("nextCursor", null);
        result.put("size", size);
        result.put("hasNext", false);
        return ok(result, request);
    }

    @GetMapping("/{userId}/following")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getFollowing(
            @PathVariable String userId,
            @RequestParam(required = false) String cursor,
            @RequestParam(defaultValue = "20") int size,
            HttpServletRequest request) {

        var result = new LinkedHashMap<String, Object>();
        result.put("userId", userId);
        result.put("following", java.util.List.of());
        result.put("nextCursor", null);
        result.put("size", size);
        result.put("hasNext", false);
        return ok(result, request);
    }

    private Map<String, Object> buildUserLinks(String userId) {
        Map<String, Object> links = new LinkedHashMap<>();
        links.put("self", link("self", "/api/v2/users/" + userId));
        links.put("posts", link("posts", "/api/v2/users/" + userId + "/posts"));
        links.put("followers", link("followers", "/api/v2/users/" + userId + "/followers"));
        links.put("following", link("following", "/api/v2/users/" + userId + "/following"));
        return links;
    }
}
