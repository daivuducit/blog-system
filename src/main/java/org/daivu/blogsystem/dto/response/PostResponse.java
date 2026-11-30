package org.daivu.blogsystem.dto.response;

import org.daivu.blogsystem.entity.Post;
import org.daivu.blogsystem.entity.User;

import java.time.LocalDateTime;
import java.util.List;

public record PostResponse(
        Long id,
        String title,
        String content,
        AuthorSummary author,
        long likeCount,
        boolean likedByMe,
        List<AttachmentResponse> attachments,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {

    public record AuthorSummary(Long id, String username, String fullName) {
        public static AuthorSummary from(User user) {
            return new AuthorSummary(user.getId(), user.getUsername(), user.getFullName());
        }
    }

    public static PostResponse from(Post post, long likeCount, boolean likedByMe) {
        return new PostResponse(
                post.getId(),
                post.getTitle(),
                post.getContent(),
                AuthorSummary.from(post.getAuthor()),
                likeCount,
                likedByMe,
                post.getAttachments().stream().map(AttachmentResponse::from).toList(),
                post.getCreatedAt(),
                post.getUpdatedAt()
        );
    }
}
