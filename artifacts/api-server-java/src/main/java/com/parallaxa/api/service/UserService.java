package com.parallaxa.api.service;

import com.parallaxa.api.dto.MapResponse;
import com.parallaxa.api.dto.UserDto;
import com.parallaxa.api.dto.UserSummaryDto;
import com.parallaxa.api.entity.Follow;
import com.parallaxa.api.entity.User;
import com.parallaxa.api.exception.ApiException;
import com.parallaxa.api.exception.ErrorCode;
import com.parallaxa.api.repository.FollowRepository;
import com.parallaxa.api.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class UserService {
    private final UserRepository userRepository;
    private final FollowRepository followRepository;
    private final AuthService authService;
    private final NotificationService notificationService;

    public UserDto getUser(String userId) {
        if ("me".equals(userId)) {
            throw new ApiException(ErrorCode.UNAUTHORIZED);
        }
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ApiException(ErrorCode.USER_NOT_FOUND, userId));
        return authService.mapToDto(user);
    }

    @Transactional
    public UserDto updateProfile(String userId, Map<String, Object> updates) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ApiException(ErrorCode.USER_NOT_FOUND, userId));

        if (updates != null) {
            if (updates.containsKey("displayName") && updates.get("displayName") instanceof String dn && !dn.isBlank()) {
                user.setDisplayName(dn.trim());
            }
            if (updates.containsKey("bio") && updates.get("bio") instanceof String bio) {
                user.setBio(bio);
            }
            if (updates.containsKey("website") && updates.get("website") instanceof String website) {
                user.setWebsite(website);
            }
            if (updates.containsKey("avatarUrl") && updates.get("avatarUrl") instanceof String avatarUrl) {
                user.setAvatarUrl(avatarUrl);
            }
            if (updates.containsKey("isPrivate") && updates.get("isPrivate") instanceof Boolean isPrivate) {
                user.setPrivate(isPrivate);
            }
        }

        return authService.mapToDto(userRepository.save(user));
    }

    @Transactional
    public MapResponse followUser(String followerId, String followingId) {
        if (followerId.equals(followingId)) {
            throw new ApiException(ErrorCode.CANNOT_FOLLOW_SELF);
        }

        User follower = userRepository.findById(followerId)
                .orElseThrow(() -> new ApiException(ErrorCode.USER_NOT_FOUND, followerId));
        User following = userRepository.findById(followingId)
                .orElseThrow(() -> new ApiException(ErrorCode.USER_NOT_FOUND, followingId));

        if (followRepository.existsByFollowerAndFollowing(follower, following)) {
            return MapResponse.builder().put("message", "Already following").build();
        }

        Follow follow = Follow.builder().follower(follower).following(following).build();
        followRepository.save(follow);

        follower.setFollowingCount(follower.getFollowingCount() + 1);
        following.setFollowersCount(following.getFollowersCount() + 1);
        userRepository.save(follower);
        userRepository.save(following);

        // Trigger notification
        notificationService.createNotification(following, follower, "follow", null, null, null);

        return MapResponse.builder().put("message", "Followed").build();
    }

    @Transactional
    public MapResponse unfollowUser(String followerId, String followingId) {
        User follower = userRepository.findById(followerId)
                .orElseThrow(() -> new ApiException(ErrorCode.USER_NOT_FOUND, followerId));
        User following = userRepository.findById(followingId)
                .orElseThrow(() -> new ApiException(ErrorCode.USER_NOT_FOUND, followingId));

        followRepository.findByFollowerAndFollowing(follower, following).ifPresent(follow -> {
            followRepository.delete(follow);
            follower.setFollowingCount(Math.max(0, follower.getFollowingCount() - 1));
            following.setFollowersCount(Math.max(0, following.getFollowersCount() - 1));
            userRepository.save(follower);
            userRepository.save(following);
        });

        return MapResponse.builder().put("message", "Unfollowed").build();
    }

    @Transactional(readOnly = true)
    public List<UserSummaryDto> getFollowers(String userId, String viewerId) {
        User target = userRepository.findById(userId)
                .orElseThrow(() -> new ApiException(ErrorCode.USER_NOT_FOUND, userId));

        User viewer = viewerId != null ? userRepository.findById(viewerId).orElse(null) : null;

        return followRepository.findByFollowing(target).stream()
                .map(Follow::getFollower)
                .map(u -> UserSummaryDto.builder()
                        .id(u.getId())
                        .username(u.getUsername())
                        .displayName(u.getDisplayName())
                        .avatarUrl(u.getAvatarUrl())
                        .isVerified(u.isVerified())
                        .isFollowing(viewer != null && followRepository.existsByFollowerAndFollowing(viewer, u))
                        .build())
                .toList();
    }

    @Transactional(readOnly = true)
    public List<UserSummaryDto> getFollowing(String userId, String viewerId) {
        User target = userRepository.findById(userId)
                .orElseThrow(() -> new ApiException(ErrorCode.USER_NOT_FOUND, userId));

        User viewer = viewerId != null ? userRepository.findById(viewerId).orElse(null) : null;

        return followRepository.findByFollower(target).stream()
                .map(Follow::getFollowing)
                .map(u -> UserSummaryDto.builder()
                        .id(u.getId())
                        .username(u.getUsername())
                        .displayName(u.getDisplayName())
                        .avatarUrl(u.getAvatarUrl())
                        .isVerified(u.isVerified())
                        .isFollowing(viewer != null && followRepository.existsByFollowerAndFollowing(viewer, u))
                        .build())
                .toList();
    }
}
