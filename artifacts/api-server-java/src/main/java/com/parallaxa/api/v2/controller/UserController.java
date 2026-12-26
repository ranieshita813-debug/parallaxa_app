package com.parallaxa.api.v2.controller;

import com.parallaxa.api.dto.ApiResponse;
import com.parallaxa.api.dto.PostDto;
import com.parallaxa.api.dto.UserDto;
import com.parallaxa.api.dto.UserSummaryDto;
import com.parallaxa.api.exception.ApiException;
import com.parallaxa.api.exception.ErrorCode;
import com.parallaxa.api.service.PostService;
import com.parallaxa.api.service.UserService;
import com.parallaxa.api.v2.dto.CursorPage;
import com.parallaxa.api.v2.dto.V2PostDto;
import com.parallaxa.api.v2.dto.V2UserDto;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.time.ZoneId;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * v2 User Controller — profiles with V2UserDto and HATEOAS links.
 */
@Validated
@RestController
@RequestMapping("/api/v2/users")
@RequiredArgsConstructor
public class UserController extends BaseV2Controller {

    private final UserService userService;
    private final PostService postService;

    @GetMapping("/{userId}")
    public ResponseEntity<ApiResponse<V2UserDto>> getUser(
            @PathVariable String userId,
            @AuthenticationPrincipal UserDetails userDetails,
            HttpServletRequest request) {

        String id = "me".equals(userId) && userDetails != null ? userDetails.getUsername() : userId;
        UserDto userDto = userService.getUser(id);
        boolean isSelf = userDetails != null && userDetails.getUsername().equals(userDto.getId());
        return ok(toV2User(userDto, isSelf), request);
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
        return ok(toV2User(userDto, true), request);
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
            @AuthenticationPrincipal UserDetails userDetails,
            HttpServletRequest request) {

        int safeSize = Math.max(1, Math.min(size, 100));
        String viewerId = userDetails != null ? userDetails.getUsername() : null;
        List<UserSummaryDto> all = userService.getFollowers(userId, viewerId);

        int startIdx = 0;
        if (cursor != null && !cursor.isBlank()) {
            for (int i = 0; i < all.size(); i++) {
                if (all.get(i).getId().equals(cursor)) {
                    startIdx = i + 1;
                    break;
                }
            }
        }
        int endIdx = Math.min(startIdx + safeSize, all.size());
        List<UserSummaryDto> slice = all.subList(startIdx, endIdx);
        boolean hasNext = endIdx < all.size();
        String nextCursor = hasNext && !slice.isEmpty() ? slice.get(slice.size() - 1).getId() : null;

        var result = new LinkedHashMap<String, Object>();
        result.put("userId", userId);
        result.put("followers", slice);
        result.put("items", slice);
        result.put("nextCursor", nextCursor);
        result.put("size", safeSize);
        result.put("hasNext", hasNext);
        result.put("totalElements", all.size());
        return ok(result, request);
    }

    @GetMapping("/{userId}/following")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getFollowing(
            @PathVariable String userId,
            @RequestParam(required = false) String cursor,
            @RequestParam(defaultValue = "20") int size,
            @AuthenticationPrincipal UserDetails userDetails,
            HttpServletRequest request) {

        int safeSize = Math.max(1, Math.min(size, 100));
        String viewerId = userDetails != null ? userDetails.getUsername() : null;
        List<UserSummaryDto> all = userService.getFollowing(userId, viewerId);

        int startIdx = 0;
        if (cursor != null && !cursor.isBlank()) {
            for (int i = 0; i < all.size(); i++) {
                if (all.get(i).getId().equals(cursor)) {
                    startIdx = i + 1;
                    break;
                }
            }
        }
        int endIdx = Math.min(startIdx + safeSize, all.size());
        List<UserSummaryDto> slice = all.subList(startIdx, endIdx);
        boolean hasNext = endIdx < all.size();
        String nextCursor = hasNext && !slice.isEmpty() ? slice.get(slice.size() - 1).getId() : null;

        var result = new LinkedHashMap<String, Object>();
        result.put("userId", userId);
        result.put("following", slice);
        result.put("items", slice);
        result.put("nextCursor", nextCursor);
        result.put("size", safeSize);
        result.put("hasNext", hasNext);
        result.put("totalElements", all.size());
        return ok(result, request);
    }

    @GetMapping("/{userId}/posts")
    public ResponseEntity<ApiResponse<CursorPage<V2PostDto>>> getUserPosts(
            @PathVariable String userId,
            @RequestParam(required = false) String cursor,
            @RequestParam(defaultValue = "20") int size,
            @AuthenticationPrincipal UserDetails userDetails,
            HttpServletRequest request) {

        int safeSize = Math.max(1, Math.min(size, 100));
        String viewerId = userDetails != null ? userDetails.getUsername() : null;
        List<PostDto> all = postService.getUserPosts(viewerId, userId).getPosts();

        int startIdx = 0;
        if (cursor != null && !cursor.isBlank()) {
            for (int i = 0; i < all.size(); i++) {
                if (all.get(i).getId().equals(cursor)) {
                    startIdx = i + 1;
                    break;
                }
            }
        }
        int endIdx = Math.min(startIdx + safeSize, all.size());
        List<V2PostDto> items = all.subList(startIdx, endIdx).stream()
                .map(this::toV2Post)
                .toList();
        boolean hasNext = endIdx < all.size();
        String nextCursor = hasNext && !items.isEmpty() ? items.get(items.size() - 1).getId() : null;

        return ok(CursorPage.of(items, nextCursor, safeSize, hasNext, all.size()), request);
    }

    private V2UserDto toV2User(UserDto userDto, boolean includeEmail) {
        return V2UserDto.builder()
                .id(userDto.getId())
                .username(userDto.getUsername())
                .email(includeEmail ? userDto.getEmail() : "")
                .displayName(userDto.getDisplayName())
                .bio(userDto.getBio())
                .avatarUrl(userDto.getAvatarUrl())
                .website(userDto.getWebsite())
                .verificationStatus(userDto.getVerificationStatus())
                .role(userDto.getRole())
                .twoFactorEnabled(userDto.isTwoFactorEnabled())
                .isVerified(userDto.isVerified())
                .isPrivate(userDto.isPrivate())
                .followersCount(userDto.getFollowersCount())
                .followingCount(userDto.getFollowingCount())
                .postsCount(userDto.getPostsCount())
                .createdAt(userDto.getCreatedAt() != null
                        ? userDto.getCreatedAt().atZone(ZoneId.systemDefault()).toInstant()
                        : null)
                ._links(buildUserLinks(userDto.getId()))
                .build();
    }

    private V2PostDto toV2Post(PostDto post) {
        var builder = V2PostDto.builder()
                .id(post.getId())
                .parentPostId(post.getParentPostId())
                .content(post.getContent())
                .imageUrl(post.getImageUrl())
                .videoUrl(post.getVideoUrl())
                .location(post.getLocation())
                .likesCount(post.getLikesCount())
                .repostsCount(post.getRepostsCount())
                .repliesCount(post.getRepliesCount())
                .isLiked(post.isLiked())
                .isSaved(post.isSaved())
                .createdAt(post.getCreatedAt() != null
                        ? post.getCreatedAt().atZone(ZoneId.systemDefault()).toInstant()
                        : null);

        if (post.getAuthor() != null) {
            builder.author(V2UserDto.builder()
                    .id(post.getAuthor().getId())
                    .username(post.getAuthor().getUsername())
                    .email("")
                    .displayName(post.getAuthor().getDisplayName())
                    .avatarUrl(post.getAuthor().getAvatarUrl())
                    .isVerified(post.getAuthor().isVerified())
                    .build());
        }

        if (post.getRepostOf() != null) {
            builder.repostOf(toV2Post(post.getRepostOf()));
        }

        if (post.getHashtags() != null) {
            builder.hashtags(post.getHashtags());
        }

        return builder.build();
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
