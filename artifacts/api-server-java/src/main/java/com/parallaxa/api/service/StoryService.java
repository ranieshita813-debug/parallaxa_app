package com.parallaxa.api.service;

import com.parallaxa.api.entity.Story;
import com.parallaxa.api.entity.User;
import com.parallaxa.api.exception.ApiException;
import com.parallaxa.api.exception.ErrorCode;
import com.parallaxa.api.repository.FollowRepository;
import com.parallaxa.api.repository.StoryRepository;
import com.parallaxa.api.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class StoryService {
    private final StoryRepository storyRepository;
    private final UserRepository userRepository;
    private final FollowRepository followRepository;

    @Transactional(readOnly = true)
    public List<Map<String, Object>> getStories(String userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ApiException(ErrorCode.USER_NOT_FOUND, userId));
        List<User> following = followRepository.findByFollower(user).stream()
                .map(f -> f.getFollowing())
                .collect(Collectors.toList());
        following.add(user);

        List<Story> activeStories = storyRepository.findByUserInAndExpiresAtAfterOrderByCreatedAtDesc(following, LocalDateTime.now());

        Map<String, List<Story>> grouped = activeStories.stream()
                .collect(Collectors.groupingBy(s -> s.getUser().getId()));

        List<Map<String, Object>> result = new ArrayList<>();
        for (Map.Entry<String, List<Story>> entry : grouped.entrySet()) {
            User storyUser = userRepository.findById(entry.getKey())
                    .orElseThrow(() -> new ApiException(ErrorCode.USER_NOT_FOUND, entry.getKey()));
            Map<String, Object> group = new HashMap<>();
            Map<String, Object> userMap = new HashMap<>();
            userMap.put("id", storyUser.getId());
            userMap.put("username", storyUser.getUsername());
            userMap.put("displayName", storyUser.getDisplayName());
            userMap.put("avatarUrl", storyUser.getAvatarUrl() != null ? storyUser.getAvatarUrl() : "");
            group.put("user", userMap);
            group.put("stories", entry.getValue().stream().map(this::mapToDto).collect(Collectors.toList()));

            boolean hasUnviewed = entry.getValue().stream().anyMatch(s -> s.getViewsCount() == 0);
            group.put("hasUnviewed", hasUnviewed);

            result.add(group);
        }

        return result;
    }

    @Transactional
    public void viewStory(String storyId) {
        Story story = storyRepository.findById(storyId)
                .orElseThrow(() -> new ApiException(ErrorCode.RESOURCE_NOT_FOUND, storyId));
        story.setViewsCount(story.getViewsCount() + 1);
        storyRepository.save(story);
    }

    @Transactional
    public Map<String, Object> createStory(String userId, String mediaUrl, String mediaType, int duration) {
        if (mediaUrl == null || mediaUrl.isBlank()) {
            throw new ApiException(ErrorCode.MISSING_REQUIRED_FIELD, "mediaUrl");
        }
        if (mediaType == null || mediaType.isBlank()) {
            throw new ApiException(ErrorCode.MISSING_REQUIRED_FIELD, "mediaType");
        }

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ApiException(ErrorCode.USER_NOT_FOUND, userId));

        Story story = Story.builder()
                .id(UUID.randomUUID().toString())
                .user(user)
                .mediaUrl(mediaUrl)
                .mediaType(mediaType)
                .duration(duration > 0 ? duration : 5)
                .expiresAt(LocalDateTime.now().plusHours(24))
                .build();
        return mapToDto(storyRepository.save(story));
    }

    public Map<String, Object> mapToDto(Story story) {
        Map<String, Object> dto = new HashMap<>();
        dto.put("id", story.getId());
        dto.put("userId", story.getUser().getId());
        dto.put("mediaUrl", story.getMediaUrl());
        dto.put("mediaType", story.getMediaType());
        dto.put("duration", story.getDuration());
        dto.put("viewsCount", story.getViewsCount());
        dto.put("createdAt", story.getCreatedAt() != null ? story.getCreatedAt() : LocalDateTime.now());
        dto.put("expiresAt", story.getExpiresAt());
        return dto;
    }
}
