package com.parallaxa.api.v2.controller;

import com.parallaxa.api.dto.AdminUserDto;
import com.parallaxa.api.dto.ApiResponse;
import com.parallaxa.api.entity.User;
import com.parallaxa.api.exception.ApiException;
import com.parallaxa.api.exception.ErrorCode;
import com.parallaxa.api.repository.ConversationRepository;
import com.parallaxa.api.repository.PostRepository;
import com.parallaxa.api.repository.StoryRepository;
import com.parallaxa.api.repository.UserRepository;
import com.parallaxa.api.service.PostService;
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
 * v2 Admin Controller — administrative operations (ADMIN role required).
 */
@Validated
@RestController
@RequestMapping("/api/v2/admin")
@RequiredArgsConstructor
public class AdminController extends BaseV2Controller {

    private final UserRepository userRepository;
    private final PostRepository postRepository;
    private final StoryRepository storyRepository;
    private final ConversationRepository conversationRepository;
    private final PostService postService;

    @GetMapping("/users")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<Map<String, Object>>> listUsers(
            @AuthenticationPrincipal UserDetails userDetails,
            @RequestParam(required = false) String cursor,
            @RequestParam(defaultValue = "50") int size,
            HttpServletRequest request) {

        if (userDetails == null) {
            throw new ApiException(ErrorCode.UNAUTHORIZED);
        }

        int safeSize = Math.max(1, Math.min(size, 100));
        List<AdminUserDto> all = userRepository.findAll().stream()
                .map(AdminUserDto::from)
                .toList();

        int startIdx = 0;
        if (cursor != null && !cursor.isBlank()) {
            for (int i = 0; i < all.size(); i++) {
                if (all.get(i).id().equals(cursor)) {
                    startIdx = i + 1;
                    break;
                }
            }
        }
        int endIdx = Math.min(startIdx + safeSize, all.size());
        List<AdminUserDto> items = all.subList(startIdx, endIdx);
        boolean hasNext = endIdx < all.size();
        String nextCursor = hasNext && !items.isEmpty() ? items.get(items.size() - 1).id() : null;

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("items", items);
        data.put("nextCursor", nextCursor);
        data.put("size", safeSize);
        data.put("hasNext", hasNext);
        data.put("totalElements", (long) all.size());

        return ok(data, request);
    }

    @GetMapping("/users/{userId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<AdminUserDto>> getUser(
            @AuthenticationPrincipal UserDetails userDetails,
            @PathVariable String userId,
            HttpServletRequest request) {

        if (userDetails == null) {
            throw new ApiException(ErrorCode.UNAUTHORIZED);
        }

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ApiException(ErrorCode.USER_NOT_FOUND, userId));
        return ok(AdminUserDto.from(user), request);
    }

    @PutMapping("/users/{userId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<AdminUserDto>> updateUser(
            @AuthenticationPrincipal UserDetails userDetails,
            @PathVariable String userId,
            @RequestBody Map<String, Object> updates,
            HttpServletRequest request) {

        if (userDetails == null) {
            throw new ApiException(ErrorCode.UNAUTHORIZED);
        }

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ApiException(ErrorCode.USER_NOT_FOUND, userId));

        if (updates != null) {
            if (updates.get("role") instanceof String role && !role.isBlank()) {
                user.setRole(role.trim().toLowerCase());
            }
            if (updates.get("isFrozen") instanceof Boolean frozen) {
                user.setFrozen(frozen);
            } else if (updates.get("frozen") instanceof Boolean frozen) {
                user.setFrozen(frozen);
            }
            if (updates.get("isVerified") instanceof Boolean verified) {
                user.setVerified(verified);
            } else if (updates.get("verified") instanceof Boolean verified) {
                user.setVerified(verified);
            }
            if (updates.get("verificationStatus") instanceof String status && !status.isBlank()) {
                user.setVerificationStatus(status);
            }
            if (updates.get("displayName") instanceof String displayName && !displayName.isBlank()) {
                user.setDisplayName(displayName.trim());
            }
        }

        return ok(AdminUserDto.from(userRepository.save(user)), request);
    }

    @DeleteMapping("/users/{userId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<Void>> deleteUser(
            @AuthenticationPrincipal UserDetails userDetails,
            @PathVariable String userId,
            HttpServletRequest request) {

        if (userDetails == null) {
            throw new ApiException(ErrorCode.UNAUTHORIZED);
        }

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ApiException(ErrorCode.USER_NOT_FOUND, userId));
        user.setFrozen(true);
        userRepository.save(user);
        return noContent(request);
    }

    @PostMapping("/users/{userId}/freeze")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<AdminUserDto>> freezeUser(
            @AuthenticationPrincipal UserDetails userDetails,
            @PathVariable String userId,
            HttpServletRequest request) {

        if (userDetails == null) {
            throw new ApiException(ErrorCode.UNAUTHORIZED);
        }

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ApiException(ErrorCode.USER_NOT_FOUND, userId));
        user.setFrozen(true);
        return ok(AdminUserDto.from(userRepository.save(user)), request);
    }

    @PostMapping("/users/{userId}/unfreeze")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<AdminUserDto>> unfreezeUser(
            @AuthenticationPrincipal UserDetails userDetails,
            @PathVariable String userId,
            HttpServletRequest request) {

        if (userDetails == null) {
            throw new ApiException(ErrorCode.UNAUTHORIZED);
        }

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ApiException(ErrorCode.USER_NOT_FOUND, userId));
        user.setFrozen(false);
        return ok(AdminUserDto.from(userRepository.save(user)), request);
    }

    @PostMapping("/users/{userId}/approve-verification")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<AdminUserDto>> approveVerification(
            @AuthenticationPrincipal UserDetails userDetails,
            @PathVariable String userId,
            HttpServletRequest request) {

        if (userDetails == null) {
            throw new ApiException(ErrorCode.UNAUTHORIZED);
        }

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ApiException(ErrorCode.USER_NOT_FOUND, userId));
        user.setVerified(true);
        user.setVerificationStatus("approved");
        return ok(AdminUserDto.from(userRepository.save(user)), request);
    }

    @DeleteMapping("/posts/{postId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<Void>> deletePost(
            @AuthenticationPrincipal UserDetails userDetails,
            @PathVariable String postId,
            HttpServletRequest request) {

        if (userDetails == null) {
            throw new ApiException(ErrorCode.UNAUTHORIZED);
        }

        postService.adminDeletePost(postId);
        return noContent(request);
    }

    @GetMapping("/stats")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getStats(
            @AuthenticationPrincipal UserDetails userDetails,
            HttpServletRequest request) {

        if (userDetails == null) {
            throw new ApiException(ErrorCode.UNAUTHORIZED);
        }

        long users = userRepository.count();
        long posts = postRepository.count();
        long stories = storyRepository.count();
        long conversations = conversationRepository.count();

        Map<String, Object> stats = new LinkedHashMap<>();
        stats.put("totalUsers", users);
        stats.put("totalPosts", posts);
        stats.put("totalStories", stories);
        stats.put("totalConversations", conversations);
        stats.put("uptime", System.currentTimeMillis());

        return ok(stats, request);
    }
}
