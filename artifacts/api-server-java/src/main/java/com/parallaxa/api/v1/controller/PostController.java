package com.parallaxa.api.v1.controller;

import com.parallaxa.api.dto.ApiResponse;
import com.parallaxa.api.dto.PostDto;
import com.parallaxa.api.exception.ApiException;
import com.parallaxa.api.exception.ErrorCode;
import com.parallaxa.api.service.PostService;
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

import java.util.List;
import java.util.Map;

/**
 * v1 Post Controller — posts, likes, saves, reposts.
 *
 * Endpoints:
 *   GET     /api/v1/posts                      — feed (paginated, public)
 *   GET     /api/v1/posts/{postId}             — post detail (public)
 *   POST    /api/v1/posts                      — create post (auth)
 *   PUT     /api/v1/posts/{postId}             — update post (auth, owner)
 *   DELETE  /api/v1/posts/{postId}             — delete post (auth, owner)
 *   POST    /api/v1/posts/{postId}/like        — like post (auth)
 *   DELETE  /api/v1/posts/{postId}/like        — unlike post (auth)
 *   POST    /api/v1/posts/{postId}/save        — save post (auth)
 *   DELETE  /api/v1/posts/{postId}/save        — unsave post (auth)
 *   POST    /api/v1/posts/{postId}/repost      — repost (auth)
 *   GET     /api/v1/posts/saved                — saved posts (auth)
 *   GET     /api/v1/users/{userId}/posts       — user's posts (public)
 */
@Validated
@RestController
@RequestMapping("/api/v1/posts")
@RequiredArgsConstructor
public class PostController extends BaseApiController {

    private final PostService postService;

    @GetMapping
    public ResponseEntity<ApiResponse<Map<String, Object>>> getFeed(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @AuthenticationPrincipal UserDetails userDetails,
            HttpServletRequest request) {

        String viewerId = userDetails != null ? userDetails.getUsername() : null;
        var feed = postService.getFeed(viewerId, page, size);

        var result = Map.of(
                "posts", feed.get("posts"),
                "page", page,
                "size", size,
                "total", feed.get("total")
        );

        return ok(paginate(ApiResponse.ok(result), page, size, (Long) feed.get("total")), request);
    }

    @GetMapping("/{postId}")
    public ResponseEntity<ApiResponse<PostDto>> getPost(
            @PathVariable String postId,
            @AuthenticationPrincipal UserDetails userDetails,
            HttpServletRequest request) {

        String viewerId = userDetails != null ? userDetails.getUsername() : null;
        PostDto post = postService.getPost(postId, viewerId);

        if (post == null) {
            throw new ApiException(ErrorCode.POST_NOT_FOUND, postId);
        }

        return ok(post, request);
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ApiResponse<PostDto>> createPost(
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

        return created(created, request);
    }

    @PutMapping("/{postId}")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ApiResponse<PostDto>> updatePost(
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

        return ok(updated, request);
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

    @PostMapping("/{postId}/repost")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ApiResponse<PostDto>> repost(
            @AuthenticationPrincipal UserDetails userDetails,
            @PathVariable String postId,
            HttpServletRequest request) {

        if (userDetails == null) {
            throw new ApiException(ErrorCode.UNAUTHORIZED);
        }

        PostDto reposted = postService.repost(postId, userDetails.getUsername());
        return created(reposted, request);
    }

    @GetMapping("/saved")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getSavedPosts(
            @AuthenticationPrincipal UserDetails userDetails,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            HttpServletRequest request) {

        if (userDetails == null) {
            throw new ApiException(ErrorCode.UNAUTHORIZED);
        }

        var saved = postService.getSavedPosts(userDetails.getUsername(), page, size);
        return ok(paginate(ApiResponse.ok(saved), page, size, (Long) saved.get("total")), request);
    }

    @GetMapping("/users/{userId}")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getUserPosts(
            @PathVariable String userId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            HttpServletRequest request) {

        var posts = postService.getUserPosts(userId, page, size);
        return ok(paginate(ApiResponse.ok(posts), page, size, (Long) posts.get("total")), request);
    }
}
