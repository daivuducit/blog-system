package org.daivu.blogsystem.dto.response;

import org.daivu.blogsystem.entity.Attachment;

import java.time.LocalDateTime;

public record AttachmentResponse(
        Long id,
        String fileName,
        String contentType,
        long size,
        String url,
        LocalDateTime createdAt
) {
    public static AttachmentResponse from(Attachment attachment) {
        return new AttachmentResponse(
                attachment.getId(),
                attachment.getOriginalName(),
                attachment.getContentType(),
                attachment.getSize(),
                "/api/attachments/" + attachment.getId() + "/download",
                attachment.getCreatedAt()
        );
    }
}
