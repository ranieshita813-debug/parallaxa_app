package com.parallaxa.api.v1.controller;

import com.parallaxa.api.dto.ApiResponse;
import com.parallaxa.api.dto.CreatePostRequest;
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

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * v1 Post Controller — posts, likes, saves, reposts.
 *
 * Endpoints:
 *   GET     /api/v1/posts                      — feed (paginated, public)
 *   GET     /api/v1/posts/{postId}             — post detail (public)
 *   POST    /api/v1/posts                      — create post (auth)
 *   DELETE  /api/v1/posts/{postId}             — delete post (auth, owner)
 *   POST    /api/v1/posts/{postId}/like        — like post (auth)
 *   DELETE  /api/v1/posts/{postId}/like        — unlike post (auth)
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
        var feed = postService.getFeed(viewerId, size);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("posts", feed.getPosts());
        result.put("page", page);
        result.put("size", size);
        result.put("total", (long) feed.getPosts().size());

        return ok(paginate(ApiResponse.ok(result), page, size, (long) feed.getPosts().size()), request);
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

        CreatePostRequest createRequest = new CreatePostRequest();
        createRequest.setContent(content);
        createRequest.setImageUrl(image != null ? image.getOriginalFilename() : null);
        createRequest.setVideoUrl(video != null ? video.getOriginalFilename() : null);
        createRequest.setLocation(location);

        PostDto created = postService.createPost(userDetails.getUsername(), createRequest);

        return created(created, request);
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

        postService.deletePost(postId, userDetails.getUsername());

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

        postService.likePost(userDetails.getUsername(), postId);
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

        postService.unlikePost(userDetails.getUsername(), postId);
        return ok(Map.of("liked", false, "postId", postId), request);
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

        var saved = postService.getSavedPosts(userDetails.getUsername());
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("posts", saved.getPosts());
        result.put("page", page);
        result.put("size", size);
        result.put("total", (long) saved.getPosts().size());
        return ok(paginate(ApiResponse.ok(result), page, size, (long) saved.getPosts().size()), request);
    }

    @GetMapping("/users/{userId}")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getUserPosts(
            @PathVariable String userId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            HttpServletRequest request) {

        String viewerId = null;
        var posts = postService.getUserPosts(viewerId, userId);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("posts", posts.getPosts());
        result.put("page", page);
        result.put("size", size);
        result.put("total", (long) posts.getPosts().size());
        return ok(paginate(ApiResponse.ok(result), page, size, (long) posts.getPosts().size()), request);
    }
}
