package com.parallaxa.api.v2.controller;

import com.parallaxa.api.dto.ApiResponse;
import com.parallaxa.api.dto.PostDto;
import com.parallaxa.api.exception.ApiException;
import com.parallaxa.api.exception.ErrorCode;
import com.parallaxa.api.service.PostService;
import com.parallaxa.api.v2.dto.CursorPage;
import com.parallaxa.api.v2.dto.V2PostDto;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * v2 Post Controller — cursor-paginated feed, V2PostDto with HATEOAS links.
 *
 * Endpoints:
 *   GET     /api/v2/posts                      — cursor-paginated feed (public)
 *   GET     /api/v2/posts/{postId}             — post detail (public)
 *   POST    /api/v2/posts                      — create post (auth)
 *   PUT     /api/v2/posts/{postId}             — update post (auth, owner)
 *   DELETE  /api/v2/posts/{postId}             — delete post (auth, owner)
 *   POST    /api/v2/posts/{postId}/like        — like post (auth)
 *   DELETE  /api/v2/posts/{postId}/like        — unlike post (auth)
 *   POST    /api/v2/posts/{postId}/save        — save post (auth)
 *   DELETE  /api/v2/posts/{postId}/save        — unsave post (auth)
 *   GET     /api/v2/posts/saved                — cursor-paginated saved posts (auth)
 *   GET     /api/v2/users/{userId}/posts       — cursor-paginated user posts (public)
 */
@Validated
@RestController
@RequestMapping("/api/v2/posts")
@RequiredArgsConstructor
public class PostController extends BaseV2Controller {

    private final PostService postService;

    @GetMapping
    public ResponseEntity<ApiResponse<CursorPage<V2PostDto>>> getFeed(
            @RequestParam(required = false) String cursor,
            @RequestParam(defaultValue = "20") int size,
            @AuthenticationPrincipal UserDetails userDetails,
            HttpServletRequest request) {

        String viewerId = userDetails != null ? userDetails.getUsername() : null;

        // TODO: replace with real cursor-based feed from PostService
        List<V2PostDto> items = java.util.List.of();
        String nextCursor = null;

        CursorPage<V2PostDto> page = CursorPage.of(items, nextCursor, size, false, 0);
        return ok(page, request);
    }

    @GetMapping("/{postId}")
    public ResponseEntity<ApiResponse<V2PostDto>> getPost(
            @PathVariable String postId,
            @AuthenticationPrincipal UserDetails userDetails,
            HttpServletRequest request) {

        String viewerId = userDetails != null ? userDetails.getUsername() : null;
        PostDto post = postService.getPost(postId, viewerId);

        if (post == null) {
            throw new ApiException(ErrorCode.POST_NOT_FOUND, postId);
        }

        V2PostDto v2 = toV2(post, viewerId);
        return ok(v2, request);
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ApiResponse<V2PostDto>> createPost(
            @AuthenticationPrincipal UserDetails userDetails,
            @RequestPart("content") String content,
            @RequestPart(value = "image", required = false) MultipartFile image,
            @RequestPart(value = "video", required = false) MultipartFile video,
            @RequestPart(required = false) String location,
            HttpServletRequest request) {

        if (userDetails == null) {
            throw new ApiException(ErrorCode.UNAUTHORIZED);
        }

        PostDto created = postService.createPost(
                userDetails.getUsername(), content, image, video, location);

        return created(toV2(created, viewerId(userDetails)), request);
    }

    @PutMapping("/{postId}")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ApiResponse<V2PostDto>> updatePost(
            @AuthenticationPrincipal UserDetails userDetails,
            @PathVariable String postId,
            @RequestBody Map<String, Object> updates,
            HttpServletRequest request) {

        if (userDetails == null) {
            throw new ApiException(ErrorCode.UNAUTHORIZED);
        }

        PostDto updated = postService.updatePost(postId, userDetails.getUsername(), updates);

        if (updated == null) {
            throw new ApiException(ErrorCode.POST_NOT_FOUND, postId);
        }

        return ok(toV2(updated, userDetails.getUsername()), request);
    }

    @DeleteMapping("/{postId}")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ApiResponse<Void>> deletePost(
            @AuthenticationPrincipal UserDetails userDetails,
            @PathVariable String postId,
            HttpServletRequest request) {

        if (userDetails == null) {
            throw new ApiException(ErrorCode.UNAUTHORIZED);
        }

        boolean deleted = postService.deletePost(postId, userDetails.getUsername());

        if (!deleted) {
            throw new ApiException(ErrorCode.POST_NOT_FOUND, postId);
        }

        return noContent(request);
    }

    @PostMapping("/{postId}/like")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ApiResponse<Map<String, Object>>> likePost(
            @AuthenticationPrincipal UserDetails userDetails,
            @PathVariable String postId,
            HttpServletRequest request) {

        if (userDetails == null) {
            throw new ApiException(ErrorCode.UNAUTHORIZED);
        }

        postService.likePost(postId, userDetails.getUsername());
        return ok(Map.of("liked", true, "postId", postId), request);
    }

    @DeleteMapping("/{postId}/like")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ApiResponse<Map<String, Object>>> unlikePost(
            @AuthenticationPrincipal UserDetails userDetails,
            @PathVariable String postId,
            HttpServletRequest request) {

        if (userDetails == null) {
            throw new ApiException(ErrorCode.UNAUTHORIZED);
        }

        postService.unlikePost(postId, userDetails.getUsername());
        return ok(Map.of("liked", false, "postId", postId), request);
    }

    @PostMapping("/{postId}/save")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ApiResponse<Map<String, Object>>> savePost(
            @AuthenticationPrincipal UserDetails userDetails,
            @PathVariable String postId,
            HttpServletRequest request) {

        if (userDetails == null) {
            throw new ApiException(ErrorCode.UNAUTHORIZED);
        }

        postService.savePost(postId, userDetails.getUsername());
        return ok(Map.of("saved", true, "postId", postId), request);
    }

    @DeleteMapping("/{postId}/save")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ApiResponse<Map<String, Object>>> unsavePost(
            @AuthenticationPrincipal UserDetails userDetails,
            @PathVariable String postId,
            HttpServletRequest request) {

        if (userDetails == null) {
            throw new ApiException(ErrorCode.UNAUTHORIZED);
        }

        postService.unsavePost(postId, userDetails.getUsername());
        return ok(Map.of("saved", false, "postId", postId), request);
    }

    @GetMapping("/saved")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ApiResponse<CursorPage<V2PostDto>>> getSavedPosts(
            @AuthenticationPrincipal UserDetails userDetails,
            @RequestParam(required = false) String cursor,
            @RequestParam(defaultValue = "20") int size,
            HttpServletRequest request) {

        if (userDetails == null) {
            throw new ApiException(ErrorCode.UNAUTHORIZED);
        }

        // TODO: wire up cursor-paginated saved posts
        List<V2PostDto> items = java.util.List.of();
        CursorPage<V2PostDto> page = CursorPage.of(items, null, size, false, 0);
        return ok(page, request);
    }

    @GetMapping("/users/{userId}")
    public ResponseEntity<ApiResponse<CursorPage<V2PostDto>>> getUserPosts(
            @PathVariable String userId,
            @RequestParam(required = false) String cursor,
            @RequestParam(defaultValue = "20") int size,
            HttpServletRequest request) {

        // TODO: wire up cursor-paginated user posts
        List<V2PostDto> items = java.util.List.of();
        CursorPage<V2PostDto> page = CursorPage.of(items, null, size, false, 0);
        return ok(page, request);
    }

    private String viewerId(UserDetails userDetails) {
        return userDetails != null ? userDetails.getUsername() : null;
    }

    private V2PostDto toV2(PostDto post, String viewerId) {
        V2PostDto.AuthorBuilder<?, ?> builder = V2PostDto.builder()
                .id(post.getId())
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
                        ? post.getCreatedAt().atZone(java.time.ZoneId.systemDefault()).toInstant()
                        : null)
                .updatedAt(post.getUpdatedAt() != null
                        ? post.getUpdatedAt().atZone(java.time.ZoneId.systemDefault()).toInstant()
                        : null);

        if (post.getAuthor() != null) {
            builder.author(V2UserDto.builder()
                    .id(post.getAuthor().getId())
                    .username(post.getAuthor().getUsername())
                    .displayName(post.getAuthor().getDisplayName())
                    .avatarUrl(post.getAuthor().getAvatarUrl())
                    .isVerified(post.getAuthor().isVerified())
                    .build());
        }

        if (post.getRepostOf() != null) {
            builder.repostOf(toV2(post.getRepostOf(), viewerId));
        }

        if (post.getHashtags() != null) {
            builder.hashtags(post.getHashtags());
        }

        return builder._links(buildPostLinks(post.getId())).build();
    }

    private Map<String, Object> buildPostLinks(String postId) {
        Map<String, Object> links = new LinkedHashMap<>();
        links.put("self", link("self", "/api/v2/posts/" + postId));
        links.put("like", link("like", "/api/v2/posts/" + postId + "/like"));
        links.put("save", link("save", "/api/v2/posts/" + postId + "/save"));
        links.put("repost", link("repost", "/api/v2/posts/" + postId + "/repost"));
        return links;
    }
}
