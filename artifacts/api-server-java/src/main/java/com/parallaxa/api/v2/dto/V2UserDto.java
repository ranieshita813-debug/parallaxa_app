package com.parallaxa.api.v2.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

/**
 * v2 User DTO — enhanced with ISO-8601 timestamps and link support.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class V2UserDto {

    private String id;
    private String username;
    private String email;
    private String displayName;
    private String bio;
    private String avatarUrl;
    private String website;
    private String verificationStatus;
    private String role;
    private boolean twoFactorEnabled;

    @JsonProperty("isVerified")
    private boolean isVerified;

    @JsonProperty("isPrivate")
    private boolean isPrivate;

    private int followersCount;
    private int followingCount;
    private int postsCount;

    private Instant createdAt;
    private Instant updatedAt;

    // HATEOAS links
    private java.util.Map<String, Object> _links;
}
