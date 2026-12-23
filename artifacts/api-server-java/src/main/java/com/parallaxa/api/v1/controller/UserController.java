package com.parallaxa.api.v1.controller;

import com.parallaxa.api.dto.ApiResponse;
import com.parallaxa.api.dto.UserDto;
import com.parallaxa.api.exception.ApiException;
import com.parallaxa.api.exception.ErrorCode;
import com.parallaxa.api.service.UserService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * v1 User Controller — profiles, follow graph, and account settings.
 *
 * Endpoints:
 *   GET    /api/v1/users/{userId}           — get user profile (public)
 *   GET    /api/v1/users/me                 — current user (auth)
 *   PUT    /api/v1/users/me                 — update profile (auth)
 *   POST   /api/v1/users/{userId}/follow    — follow user (auth)
 *   DELETE /api/v1/users/{userId}/follow    — unfollow user (auth)
 *   GET    /api/v1/users/{userId}/followers — list followers (public)
 *   GET    /api/v1/users/{userId}/following — list following (public)
 */
@Validated
@RestController
@RequestMapping("/api/v1/users")
@RequiredArgsConstructor
public class UserController extends BaseApiController {

    private final UserService userService;

    @GetMapping("/{userId}")
    public ResponseEntity<ApiResponse<UserDto>> getUser(
            @PathVariable String userId,
            HttpServletRequest request) {

        UserDto userDto = userService.getUser(userId);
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
            HttpServletRequest request) {

        // TODO: wire up follower list pagination from FollowRepository
        var result = Map.of(
                "userId", userId,
                "followers", java.util.List.of(),
                "page", page,
                "size", size,
                "total", 0
        );
        return ok(result, request);
    }

    @GetMapping("/{userId}/following")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getFollowing(
            @PathVariable String userId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            HttpServletRequest request) {

        // TODO: wire up following list pagination from FollowRepository
        var result = Map.of(
                "userId", userId,
                "following", java.util.List.of(),
                "page", page,
                "size", size,
                "total", 0
        );
        return ok(result, request);
    }
}
