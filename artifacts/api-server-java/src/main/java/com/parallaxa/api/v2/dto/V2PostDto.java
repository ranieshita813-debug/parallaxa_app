package com.parallaxa.api.v2.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.List;

/**
 * v2 Post DTO — enhanced with ISO-8601 timestamps and link support.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class V2PostDto {

    private String id;
    private V2UserDto author;
    private String parentPostId;
    private String content;
    private String imageUrl;
    private String videoUrl;
    private String location;
    private V2PostDto repostOf;
    private List<String> hashtags;
    private int likesCount;
    private int repostsCount;
    private int repliesCount;

    @JsonProperty("isLiked")
    private boolean isLiked;

    @JsonProperty("isSaved")
    private boolean isSaved;

    private Instant createdAt;
    private Instant updatedAt;

    // HATEOAS links
    private java.util.Map<String, Object> _links;
}
