package com.parallaxa.api.v2.controller;

import com.parallaxa.api.dto.ApiResponse;
import com.parallaxa.api.dto.CreatePostRequest;
import com.parallaxa.api.dto.PostDto;
import com.parallaxa.api.exception.ApiException;
import com.parallaxa.api.exception.ErrorCode;
import com.parallaxa.api.service.FileUploadService;
import com.parallaxa.api.service.PostService;
import com.parallaxa.api.v2.dto.CursorPage;
import com.parallaxa.api.v2.dto.V2PostDto;
import com.parallaxa.api.v2.dto.V2UserDto;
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

import java.time.ZoneId;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * v2 Post Controller — cursor-paginated feed, V2PostDto with HATEOAS links.
 */
@Validated
@RestController
@RequestMapping("/api/v2/posts")
@RequiredArgsConstructor
public class PostController extends BaseV2Controller {

    private final PostService postService;
    private final FileUploadService fileUploadService;

    @GetMapping
    public ResponseEntity<ApiResponse<CursorPage<V2PostDto>>> getFeed(
            @RequestParam(required = false) String cursor,
            @RequestParam(defaultValue = "20") int size,
            @AuthenticationPrincipal UserDetails userDetails,
            HttpServletRequest request) {

        String viewerId = viewerId(userDetails);
        List<PostDto> all = postService.getFeed(viewerId, 200).getPosts();
        return ok(paginatePosts(all, cursor, size, viewerId), request);
    }

    @GetMapping("/following")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ApiResponse<CursorPage<V2PostDto>>> getFollowingFeed(
            @RequestParam(required = false) String cursor,
            @RequestParam(defaultValue = "20") int size,
            @AuthenticationPrincipal UserDetails userDetails,
            HttpServletRequest request) {

        if (userDetails == null) {
            throw new ApiException(ErrorCode.UNAUTHORIZED);
        }

        String viewerId = userDetails.getUsername();
        List<PostDto> all = postService.getFollowingFeed(viewerId, 200).getPosts();
        return ok(paginatePosts(all, cursor, size, viewerId), request);
    }

    @GetMapping("/explore")
    public ResponseEntity<ApiResponse<CursorPage<V2PostDto>>> getExplorePosts(
            @RequestParam(required = false) String cursor,
            @RequestParam(defaultValue = "20") int size,
            @AuthenticationPrincipal UserDetails userDetails,
            HttpServletRequest request) {

        String viewerId = viewerId(userDetails);
        List<PostDto> all = postService.getExplorePosts(viewerId).getPosts();
        return ok(paginatePosts(all, cursor, size, viewerId), request);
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

        String viewerId = userDetails.getUsername();
        List<PostDto> all = postService.getSavedPosts(viewerId).getPosts();
        return ok(paginatePosts(all, cursor, size, viewerId), request);
    }

    @GetMapping("/users/{userId}")
    public ResponseEntity<ApiResponse<CursorPage<V2PostDto>>> getUserPosts(
            @PathVariable String userId,
            @RequestParam(required = false) String cursor,
            @RequestParam(defaultValue = "20") int size,
            @AuthenticationPrincipal UserDetails userDetails,
            HttpServletRequest request) {

        String viewerId = viewerId(userDetails);
        List<PostDto> all = postService.getUserPosts(viewerId, userId).getPosts();
        return ok(paginatePosts(all, cursor, size, viewerId), request);
    }

    @GetMapping("/{postId}")
    public ResponseEntity<ApiResponse<V2PostDto>> getPost(
            @PathVariable String postId,
            @AuthenticationPrincipal UserDetails userDetails,
            HttpServletRequest request) {

        String viewerId = viewerId(userDetails);
        PostDto post = postService.getPost(postId, viewerId);
        return ok(toV2(post, viewerId), request);
    }

    @GetMapping("/{postId}/replies")
    public ResponseEntity<ApiResponse<CursorPage<V2PostDto>>> getPostReplies(
            @PathVariable String postId,
            @RequestParam(required = false) String cursor,
            @RequestParam(defaultValue = "20") int size,
            @AuthenticationPrincipal UserDetails userDetails,
            HttpServletRequest request) {

        String viewerId = viewerId(userDetails);
        List<PostDto> all = postService.getPostReplies(postId, viewerId).getPosts();
        return ok(paginatePosts(all, cursor, size, viewerId), request);
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ApiResponse<V2PostDto>> createPostMultipart(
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
        return created(toV2(created, viewerId(userDetails)), request);
    }

    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ApiResponse<V2PostDto>> createPostJson(
            @AuthenticationPrincipal UserDetails userDetails,
            @RequestBody CreatePostRequest createRequest,
            HttpServletRequest request) {

        if (userDetails == null) {
            throw new ApiException(ErrorCode.UNAUTHORIZED);
        }

        PostDto created = postService.createPost(userDetails.getUsername(), createRequest);
        return created(toV2(created, viewerId(userDetails)), request);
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
    public ResponseEntity<ApiResponse<V2PostDto>> repostPost(
            @AuthenticationPrincipal UserDetails userDetails,
            @PathVariable String postId,
            @RequestBody(required = false) Map<String, String> body,
            HttpServletRequest request) {

        if (userDetails == null) {
            throw new ApiException(ErrorCode.UNAUTHORIZED);
        }

        String content = body != null ? body.get("content") : null;
        PostDto reposted = postService.repostPost(userDetails.getUsername(), postId, content);
        return created(toV2(reposted, viewerId(userDetails)), request);
    }

    private CursorPage<V2PostDto> paginatePosts(List<PostDto> all, String cursor, int size, String viewerId) {
        int safeSize = Math.max(1, Math.min(size, 100));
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
                .map(p -> toV2(p, viewerId))
                .toList();
        boolean hasNext = endIdx < all.size();
        String nextCursor = hasNext && !items.isEmpty() ? items.get(items.size() - 1).getId() : null;
        return CursorPage.of(items, nextCursor, safeSize, hasNext, all.size());
    }

    private String viewerId(UserDetails userDetails) {
        return userDetails != null ? userDetails.getUsername() : null;
    }

    private V2PostDto toV2(PostDto post, String viewerId) {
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
