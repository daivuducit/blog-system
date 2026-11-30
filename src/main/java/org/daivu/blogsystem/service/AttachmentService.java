package org.daivu.blogsystem.service;

import org.daivu.blogsystem.dto.response.AttachmentResponse;
import org.daivu.blogsystem.entity.Attachment;
import org.daivu.blogsystem.entity.Post;
import org.daivu.blogsystem.entity.User;
import org.springframework.core.io.Resource;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

public interface AttachmentService {

    AttachmentResponse upload(Long postId, MultipartFile file);

    List<Attachment> attachFiles(Post post, User uploader, List<MultipartFile> files);

    Download download(Long id);

    void delete(Long id);

    record Download(Resource resource, String fileName, String contentType, long size) {
    }
}
