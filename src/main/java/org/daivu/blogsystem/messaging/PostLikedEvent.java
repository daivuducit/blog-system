package org.daivu.blogsystem.messaging;

import java.time.Instant;

public record PostLikedEvent(
        String eventId,
        Long postId,
        Long likerId,
        Long ownerId,
        Instant likedAt
) {
}
