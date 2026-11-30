package org.daivu.blogsystem.dto.response;

public record LikeResponse(
        Long postId,
        boolean liked,
        long likeCount
) {
}
