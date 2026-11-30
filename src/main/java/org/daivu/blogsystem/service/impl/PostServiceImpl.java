package org.daivu.blogsystem.service.impl;

import lombok.RequiredArgsConstructor;
import org.daivu.blogsystem.dto.request.PostRequest;
import org.daivu.blogsystem.dto.request.PostSearchCriteria;
import org.daivu.blogsystem.dto.response.LikeResponse;
import org.daivu.blogsystem.dto.response.LikerResponse;
import org.daivu.blogsystem.dto.response.PageResponse;
import org.daivu.blogsystem.dto.response.PostResponse;
import org.daivu.blogsystem.entity.Attachment;
import org.daivu.blogsystem.entity.Post;
import org.daivu.blogsystem.entity.PostLike;
import org.daivu.blogsystem.entity.User;
import org.daivu.blogsystem.exception.AppException;
import org.daivu.blogsystem.exception.ErrorCode;
import org.daivu.blogsystem.messaging.PostEventPublisher;
import org.daivu.blogsystem.messaging.PostLikedEvent;
import org.daivu.blogsystem.repository.PostLikeRepository;
import org.daivu.blogsystem.repository.PostRepository;
import org.daivu.blogsystem.security.CurrentUserProvider;
import org.daivu.blogsystem.service.AttachmentService;
import org.daivu.blogsystem.service.PostService;
import org.daivu.blogsystem.specification.PostSpecification;
import org.daivu.blogsystem.storage.FileStorageService;
import org.daivu.blogsystem.util.PageableUtils;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.time.Instant;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class PostServiceImpl implements PostService {

    private static final Set<String> SORTABLE_FIELDS = Set.of("id", "title", "createdAt", "updatedAt");
    private static final Set<String> LIKER_SORTABLE_FIELDS = Set.of("createdAt");

    private final PostRepository postRepository;
    private final PostLikeRepository postLikeRepository;
    private final CurrentUserProvider currentUserProvider;
    private final FileStorageService fileStorageService;
    private final AttachmentService attachmentService;
    private final PostEventPublisher postEventPublisher;

    @Override
    @Transactional
    public PostResponse createPost(PostRequest request, List<MultipartFile> files) {
        User author = currentUserProvider.getCurrentUser();
        String title = request.title().trim();
        assertTitleAvailable(title, null);

        Post post = postRepository.save(Post.builder()
                .title(title)
                .content(request.content().trim())
                .author(author)
                .build());

        if (files != null && !files.isEmpty()) {
            attachmentService.attachFiles(post, author, files);
        }
        return toResponse(post, author);
    }

    @Override
    @Transactional(readOnly = true)
    public PostResponse getPost(Long id) {
        Post post = findActiveWithAuthor(id);
        User viewer = currentUserProvider.findCurrentUser().orElse(null);
        return toResponse(post, viewer);
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<PostResponse> searchPosts(PostSearchCriteria criteria, Pageable pageable) {
        if (criteria.createdFrom() != null && criteria.createdTo() != null
                && criteria.createdFrom().isAfter(criteria.createdTo())) {
            throw new AppException(ErrorCode.INVALID_DATE_RANGE);
        }

        Pageable safePageable = PageableUtils.validate(
                pageable, SORTABLE_FIELDS, Sort.by(Sort.Direction.DESC, "createdAt"));
        Page<Post> page = postRepository.findAll(PostSpecification.withCriteria(criteria), safePageable);

        List<Long> postIds = page.getContent().stream().map(Post::getId).toList();
        Map<Long, Long> likeCounts = new HashMap<>();
        Set<Long> likedByViewer = new HashSet<>();

        if (!postIds.isEmpty()) {
            postLikeRepository.countByPostIds(postIds)
                    .forEach(row -> likeCounts.put(row.getPostId(), row.getTotal()));

            User viewer = currentUserProvider.findCurrentUser().orElse(null);
            if (viewer != null) {
                likedByViewer.addAll(postLikeRepository.findLikedPostIds(viewer.getId(), postIds));
            }
        }

        return PageResponse.from(page.map(post -> PostResponse.from(
                post,
                likeCounts.getOrDefault(post.getId(), 0L),
                likedByViewer.contains(post.getId()))));
    }

    @Override
    @Transactional
    public PostResponse updatePost(Long id, PostRequest request) {
        User current = currentUserProvider.getCurrentUser();
        Post post = findActiveWithAuthor(id);
        assertOwner(post, current);

        String title = request.title().trim();
        assertTitleAvailable(title, post.getId());

        post.setTitle(title);
        post.setContent(request.content().trim());

        postRepository.flush();
        return toResponse(post, current);
    }

    @Override
    @Transactional
    public void deletePost(Long id) {
        User current = currentUserProvider.getCurrentUser();
        Post post = findActiveWithAuthor(id);
        assertOwner(post, current);

        List<String> storedNames = post.getAttachments().stream().map(Attachment::getStoredName).toList();
        postRepository.delete(post);
        fileStorageService.deleteAfterCommit(storedNames);
    }

    @Override
    @Transactional
    public LikeResponse likePost(Long id) {
        User current = currentUserProvider.getCurrentUser();
        Post post = postRepository.findByIdAndAuthorDeletedAtIsNull(id)
                .orElseThrow(() -> new AppException(ErrorCode.POST_NOT_FOUND));

        if (!postLikeRepository.existsByPostIdAndUserId(post.getId(), current.getId())) {
            postLikeRepository.save(PostLike.builder().post(post).user(current).build());

            if (!post.getAuthor().getId().equals(current.getId())) {
                postEventPublisher.publishPostLiked(new PostLikedEvent(
                        UUID.randomUUID().toString(), post.getId(), current.getId(),
                        post.getAuthor().getId(), Instant.now()));
            }
        }
        return new LikeResponse(post.getId(), true, postLikeRepository.countByPostId(post.getId()));
    }

    @Override
    @Transactional
    public LikeResponse unlikePost(Long id) {
        User current = currentUserProvider.getCurrentUser();
        if (!postRepository.existsByIdAndAuthorDeletedAtIsNull(id)) {
            throw new AppException(ErrorCode.POST_NOT_FOUND);
        }

        postLikeRepository.deleteByPostIdAndUserId(id, current.getId());
        return new LikeResponse(id, false, postLikeRepository.countByPostId(id));
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<LikerResponse> getLikers(Long postId, Pageable pageable) {
        User current = currentUserProvider.getCurrentUser();
        Post post = findActiveWithAuthor(postId);
        assertOwner(post, current);

        Pageable safePageable = PageableUtils.validate(
                pageable, LIKER_SORTABLE_FIELDS, Sort.by(Sort.Direction.DESC, "createdAt"));
        Page<PostLike> page = postLikeRepository.findByPostIdAndUserDeletedAtIsNull(postId, safePageable);
        return PageResponse.from(page.map(LikerResponse::from));
    }

    private Post findActiveWithAuthor(Long id) {
        return postRepository.findActiveWithAuthorById(id)
                .orElseThrow(() -> new AppException(ErrorCode.POST_NOT_FOUND));
    }

    private void assertOwner(Post post, User user) {
        if (!post.getAuthor().getId().equals(user.getId())) {
            throw new AppException(ErrorCode.NOT_RESOURCE_OWNER);
        }
    }

    private void assertTitleAvailable(String title, Long excludePostId) {
        boolean taken = excludePostId == null
                ? postRepository.existsByTitleIgnoreCase(title)
                : postRepository.existsByTitleIgnoreCaseAndIdNot(title, excludePostId);
        if (taken) {
            throw new AppException(ErrorCode.POST_TITLE_EXISTED);
        }
    }

    private PostResponse toResponse(Post post, User viewer) {
        long likeCount = postLikeRepository.countByPostId(post.getId());
        boolean liked = viewer != null
                && postLikeRepository.existsByPostIdAndUserId(post.getId(), viewer.getId());
        return PostResponse.from(post, likeCount, liked);
    }
}
