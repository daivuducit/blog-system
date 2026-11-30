package org.daivu.blogsystem.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.daivu.blogsystem.dto.request.PostRequest;
import org.daivu.blogsystem.dto.request.PostSearchCriteria;
import org.daivu.blogsystem.dto.response.AttachmentResponse;
import org.daivu.blogsystem.dto.response.LikeResponse;
import org.daivu.blogsystem.dto.response.LikerResponse;
import org.daivu.blogsystem.dto.response.PageResponse;
import org.daivu.blogsystem.dto.response.PostResponse;
import org.daivu.blogsystem.service.AttachmentService;
import org.daivu.blogsystem.service.PostService;
import org.springframework.data.domain.Pageable;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/posts")
@RequiredArgsConstructor
public class PostController {

    private final PostService postService;
    private final AttachmentService attachmentService;

    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<PostResponse> create(@Valid @RequestBody PostRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(postService.createPost(request, List.of()));
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<PostResponse> createWithFiles(
            @Valid @RequestPart("post") PostRequest request,
            @RequestPart(name = "files", required = false) List<MultipartFile> files) {
        return ResponseEntity.status(HttpStatus.CREATED).body(postService.createPost(request, files));
    }

    @GetMapping
    public ResponseEntity<PageResponse<PostResponse>> search(
            @RequestParam(name = "keyword", required = false) String keyword,
            @RequestParam(name = "title", required = false) String title,
            @RequestParam(name = "author", required = false) String author,
            @RequestParam(name = "authorId", required = false) Long authorId,
            @RequestParam(name = "createdFrom", required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate createdFrom,
            @RequestParam(name = "createdTo", required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate createdTo,
            Pageable pageable) {
        PostSearchCriteria criteria =
                new PostSearchCriteria(keyword, title, author, authorId, createdFrom, createdTo);
        return ResponseEntity.ok(postService.searchPosts(criteria, pageable));
    }

    @GetMapping("/{id}")
    public ResponseEntity<PostResponse> getById(@PathVariable Long id) {
        return ResponseEntity.ok(postService.getPost(id));
    }

    @PutMapping("/{id}")
    public ResponseEntity<PostResponse> update(@PathVariable Long id,
                                               @Valid @RequestBody PostRequest request) {
        return ResponseEntity.ok(postService.updatePost(id, request));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        postService.deletePost(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/like")
    public ResponseEntity<LikeResponse> like(@PathVariable Long id) {
        return ResponseEntity.ok(postService.likePost(id));
    }

    @DeleteMapping("/{id}/like")
    public ResponseEntity<LikeResponse> unlike(@PathVariable Long id) {
        return ResponseEntity.ok(postService.unlikePost(id));
    }

    @GetMapping("/{id}/likes")
    public ResponseEntity<PageResponse<LikerResponse>> likers(@PathVariable Long id, Pageable pageable) {
        return ResponseEntity.ok(postService.getLikers(id, pageable));
    }

    @PostMapping(path = "/{postId}/attachments", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<AttachmentResponse> uploadAttachment(
            @PathVariable Long postId,
            @RequestParam(name = "file", required = false) MultipartFile file) {
        return ResponseEntity.status(HttpStatus.CREATED).body(attachmentService.upload(postId, file));
    }
}
