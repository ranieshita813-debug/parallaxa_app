package com.parallaxa.api.service;

import com.parallaxa.api.dto.PostDto;
import com.parallaxa.api.dto.UserDto;
import com.parallaxa.api.entity.Hashtag;
import com.parallaxa.api.entity.Post;
import com.parallaxa.api.entity.User;
import com.parallaxa.api.repository.FollowRepository;
import com.parallaxa.api.repository.HashtagRepository;
import com.parallaxa.api.repository.PostRepository;
import com.parallaxa.api.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class SearchService {
    private final UserRepository userRepository;
    private final PostRepository postRepository;
    private final HashtagRepository hashtagRepository;
    private final FollowRepository followRepository;
    private final AuthService authService;
    private final PostService postService;

    public Map<String, Object> search(String query, String type, String currentUserId) {
        Map<String, Object> results = new HashMap<>();
        String effectiveType = (type == null || type.isBlank()) ? "all" : type.trim().toLowerCase();
        String trimmedQuery = query.trim();

        List<UserDto> usersList = new ArrayList<>();
        List<PostDto> postsList = new ArrayList<>();
        List<Hashtag> hashtagsList = new ArrayList<>();

        if ("all".equals(effectiveType) || "users".equals(effectiveType)) {
            List<User> users = userRepository.findByUsernameContainingIgnoreCase(trimmedQuery);
            usersList = users.stream().map(authService::mapToDto).collect(Collectors.toList());
        }

        if ("all".equals(effectiveType) || "posts".equals(effectiveType)) {
            User viewer = currentUserId != null ? userRepository.findById(currentUserId).orElse(null) : null;
            List<Post> posts = postRepository.findByContentContainingIgnoreCaseAndParentPostIsNullAndIsArchivedFalse(trimmedQuery);
            postsList = posts.stream()
                    .filter(p -> {
                        User author = p.getAuthor();
                        if (!author.isPrivate()) return true;
                        if (viewer == null) return false;
                        if (author.getId().equals(viewer.getId())) return true;
                        return followRepository.existsByFollowerAndFollowing(viewer, author);
                    })
                    .map(p -> postService.mapToDto(p, currentUserId))
                    .collect(Collectors.toList());
        }

        if ("all".equals(effectiveType) || "hashtags".equals(effectiveType)) {
            String normalizedTag = trimmedQuery.startsWith("#") ? trimmedQuery.substring(1) : trimmedQuery;
            hashtagsList = hashtagRepository.findByNameContainingIgnoreCase(normalizedTag);
        }

        results.put("users", usersList);
        results.put("posts", postsList);
        results.put("hashtags", hashtagsList);

        return results;
    }
}
