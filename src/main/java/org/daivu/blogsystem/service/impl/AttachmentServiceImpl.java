package org.daivu.blogsystem.service.impl;

import lombok.RequiredArgsConstructor;
import org.daivu.blogsystem.dto.response.AttachmentResponse;
import org.daivu.blogsystem.entity.Attachment;
import org.daivu.blogsystem.entity.Post;
import org.daivu.blogsystem.entity.User;
import org.daivu.blogsystem.exception.AppException;
import org.daivu.blogsystem.exception.ErrorCode;
import org.daivu.blogsystem.repository.AttachmentRepository;
import org.daivu.blogsystem.repository.PostRepository;
import org.daivu.blogsystem.security.CurrentUserProvider;
import org.daivu.blogsystem.service.AttachmentService;
import org.daivu.blogsystem.storage.FileStorageService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.MediaTypeFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AttachmentServiceImpl implements AttachmentService {

    private static final int MAX_ATTACHMENTS_PER_POST = 10;
    private static final int MAX_FILE_NAME_LENGTH = 255;

    private final AttachmentRepository attachmentRepository;
    private final PostRepository postRepository;
    private final FileStorageService fileStorageService;
    private final CurrentUserProvider currentUserProvider;

    @Value("${app.upload.allowed-extensions}")
    private Set<String> allowedExtensions;

    private record PreparedFile(MultipartFile file, String originalName, String storedName, String contentType) {
    }

    @Override
    @Transactional
    public AttachmentResponse upload(Long postId, MultipartFile file) {
        User current = currentUserProvider.getCurrentUser();
        Post post = postRepository.findActiveWithAuthorById(postId)
                .orElseThrow(() -> new AppException(ErrorCode.POST_NOT_FOUND));

        if (!post.getAuthor().getId().equals(current.getId())) {
            throw new AppException(ErrorCode.NOT_RESOURCE_OWNER);
        }
        if (file == null) {
            throw new AppException(ErrorCode.INVALID_FILE);
        }

        List<Attachment> saved = attachFiles(post, current, List.of(file));
        return AttachmentResponse.from(saved.get(0));
    }

    @Override
    @Transactional
    public List<Attachment> attachFiles(Post post, User uploader, List<MultipartFile> files) {
        if (files.isEmpty()) {
            return List.of();
        }

        long existing = attachmentRepository.countByPostId(post.getId());
        if (existing + files.size() > MAX_ATTACHMENTS_PER_POST) {
            throw new AppException(ErrorCode.ATTACHMENT_LIMIT_EXCEEDED);
        }
        List<PreparedFile> prepared = files.stream().map(this::prepare).toList();

        List<Attachment> saved = new ArrayList<>();
        for (PreparedFile item : prepared) {
            fileStorageService.store(item.file(), item.storedName());
            fileStorageService.deleteOnRollback(item.storedName());

            Attachment attachment = attachmentRepository.save(Attachment.builder()
                    .originalName(item.originalName())
                    .storedName(item.storedName())
                    .contentType(item.contentType())
                    .size(item.file().getSize())
                    .uploader(uploader)
                    .post(post)
                    .build());
            post.addAttachment(attachment);
            saved.add(attachment);
        }
        return saved;
    }

    @Override
    @Transactional(readOnly = true)
    public Download download(Long id) {
        Attachment attachment = attachmentRepository.findActiveById(id)
                .orElseThrow(() -> new AppException(ErrorCode.ATTACHMENT_NOT_FOUND));

        return new Download(
                fileStorageService.load(attachment.getStoredName()),
                attachment.getOriginalName(),
                attachment.getContentType(),
                attachment.getSize());
    }

    @Override
    @Transactional
    public void delete(Long id) {
        User current = currentUserProvider.getCurrentUser();
        Attachment attachment = attachmentRepository.findById(id)
                .orElseThrow(() -> new AppException(ErrorCode.ATTACHMENT_NOT_FOUND));

        Post post = attachment.getPost();
        if (!post.getAuthor().getId().equals(current.getId())) {
            throw new AppException(ErrorCode.NOT_RESOURCE_OWNER);
        }

        post.removeAttachment(attachment);
        fileStorageService.deleteAfterCommit(List.of(attachment.getStoredName()));
    }

    private PreparedFile prepare(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new AppException(ErrorCode.INVALID_FILE);
        }

        String originalName = StringUtils.getFilename(
                StringUtils.cleanPath(Objects.requireNonNullElse(file.getOriginalFilename(), "")));
        if (!StringUtils.hasText(originalName)
                || originalName.contains("..")
                || originalName.length() > MAX_FILE_NAME_LENGTH) {
            throw new AppException(ErrorCode.INVALID_FILE);
        }

        String extension = StringUtils.getFilenameExtension(originalName);
        if (extension == null || !allowedExtensions.contains(extension.toLowerCase(Locale.ROOT))) {
            throw new AppException(ErrorCode.UNSUPPORTED_FILE_TYPE);
        }
        extension = extension.toLowerCase(Locale.ROOT);

        String contentType = MediaTypeFactory.getMediaType(originalName)
                .orElse(MediaType.APPLICATION_OCTET_STREAM)
                .toString();

        return new PreparedFile(file, originalName, UUID.randomUUID() + "." + extension, contentType);
    }
}
