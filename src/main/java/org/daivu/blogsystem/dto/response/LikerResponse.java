package org.daivu.blogsystem.dto.response;

import org.daivu.blogsystem.entity.PostLike;

import java.time.LocalDateTime;

public record LikerResponse(
        Long userId,
        String username,
        String fullName,
        LocalDateTime likedAt
) {
    public static LikerResponse from(PostLike like) {
        return new LikerResponse(
                like.getUser().getId(),
                like.getUser().getUsername(),
                like.getUser().getFullName(),
                like.getCreatedAt()
        );
    }
}
