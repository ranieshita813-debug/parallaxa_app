package com.parallaxa.api.v1.controller;

import com.parallaxa.api.dto.ApiResponse;
import com.parallaxa.api.dto.CreatePostRequest;
import com.parallaxa.api.dto.PostDto;
import com.parallaxa.api.exception.ApiException;
import com.parallaxa.api.exception.ErrorCode;
import com.parallaxa.api.service.FileUploadService;
import com.parallaxa.api.service.PostService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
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
 * v1 Post Controller — posts, likes, saves, reposts, replies, explore, following.
 */
@Validated
@RestController
@RequestMapping("/api/v1/posts")
@RequiredArgsConstructor
public class PostController extends BaseApiController {

    private final PostService postService;
    private final FileUploadService fileUploadService;

    @GetMapping
    public ResponseEntity<ApiResponse<Map<String, Object>>> getFeed(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @AuthenticationPrincipal UserDetails userDetails,
            HttpServletRequest request) {

        int safeSize = Math.max(1, Math.min(size, 100));
        int safePage = Math.max(0, page);
        String viewerId = userDetails != null ? userDetails.getUsername() : null;
        List<PostDto> all = postService.getFeed(viewerId, 200).getPosts();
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

    @GetMapping("/following")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getFollowingFeed(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @AuthenticationPrincipal UserDetails userDetails,
            HttpServletRequest request) {

        if (userDetails == null) {
            throw new ApiException(ErrorCode.UNAUTHORIZED);
        }

        int safeSize = Math.max(1, Math.min(size, 100));
        int safePage = Math.max(0, page);
        List<PostDto> all = postService.getFollowingFeed(userDetails.getUsername(), 200).getPosts();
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

    @GetMapping("/explore")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getExplorePosts(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @AuthenticationPrincipal UserDetails userDetails,
            HttpServletRequest request) {

        int safeSize = Math.max(1, Math.min(size, 100));
        int safePage = Math.max(0, page);
        String viewerId = userDetails != null ? userDetails.getUsername() : null;
        List<PostDto> all = postService.getExplorePosts(viewerId).getPosts();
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

        int safeSize = Math.max(1, Math.min(size, 100));
        int safePage = Math.max(0, page);
        List<PostDto> all = postService.getSavedPosts(userDetails.getUsername()).getPosts();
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

    @GetMapping("/users/{userId}")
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

    @GetMapping("/{postId}")
    public ResponseEntity<ApiResponse<PostDto>> getPost(
            @PathVariable String postId,
            @AuthenticationPrincipal UserDetails userDetails,
            HttpServletRequest request) {

        String viewerId = userDetails != null ? userDetails.getUsername() : null;
        PostDto post = postService.getPost(postId, viewerId);
        return ok(post, request);
    }

    @GetMapping("/{postId}/replies")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getPostReplies(
            @PathVariable String postId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @AuthenticationPrincipal UserDetails userDetails,
            HttpServletRequest request) {

        int safeSize = Math.max(1, Math.min(size, 100));
        int safePage = Math.max(0, page);
        String viewerId = userDetails != null ? userDetails.getUsername() : null;
        List<PostDto> all = postService.getPostReplies(postId, viewerId).getPosts();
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

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ApiResponse<PostDto>> createPostMultipart(
            @AuthenticationPrincipal UserDetails userDetails,
            @RequestParam(value = "content", required = false) String content,
            @RequestPart(value = "image", required = false) MultipartFile image,
            @RequestPart(value = "video", required = false) MultipartFile video,
            @RequestParam(value = "location", required = false) String location,
            @RequestParam(value = "parentPostId", required = false) String parentPostId,
            @RequestParam(value = "hashtags", required = false) List<String> hashtags,
            HttpServletRequest request) {

        if (userDetails == null) {
            throw new ApiException(ErrorCode.UNAUTHORIZED);
        }

        String imageUrl = null;
        if (image != null && !image.isEmpty()) {
            imageUrl = fileUploadService.uploadFile(image);
        }
        String videoUrl = null;
        if (video != null && !video.isEmpty()) {
            videoUrl = video.getOriginalFilename();
        }

        CreatePostRequest createRequest = CreatePostRequest.builder()
                .content(content)
                .imageUrl(imageUrl)
                .videoUrl(videoUrl)
                .location(location)
                .parentPostId(parentPostId)
                .hashtags(hashtags)
                .build();

        PostDto created = postService.createPost(userDetails.getUsername(), createRequest);
        return created(created, request);
    }

    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ApiResponse<PostDto>> createPostJson(
            @AuthenticationPrincipal UserDetails userDetails,
            @RequestBody CreatePostRequest createRequest,
            HttpServletRequest request) {

        if (userDetails == null) {
            throw new ApiException(ErrorCode.UNAUTHORIZED);
        }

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

        postService.deletePost(userDetails.getUsername(), postId);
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

    @PostMapping("/{postId}/save")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ApiResponse<Map<String, Object>>> savePost(
            @AuthenticationPrincipal UserDetails userDetails,
            @PathVariable String postId,
            HttpServletRequest request) {

        if (userDetails == null) {
            throw new ApiException(ErrorCode.UNAUTHORIZED);
        }

        return ok(postService.savePost(userDetails.getUsername(), postId).getData(), request);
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

        return ok(postService.unsavePost(userDetails.getUsername(), postId).getData(), request);
    }

    @PostMapping("/{postId}/repost")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ApiResponse<PostDto>> repostPost(
            @AuthenticationPrincipal UserDetails userDetails,
            @PathVariable String postId,
            @RequestBody(required = false) Map<String, String> body,
            HttpServletRequest request) {

        if (userDetails == null) {
            throw new ApiException(ErrorCode.UNAUTHORIZED);
        }

        String content = body != null ? body.get("content") : null;
        return created(postService.repostPost(userDetails.getUsername(), postId, content), request);
    }
}
