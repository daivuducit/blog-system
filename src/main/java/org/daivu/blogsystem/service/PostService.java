package org.daivu.blogsystem.service;

import org.daivu.blogsystem.dto.request.PostRequest;
import org.daivu.blogsystem.dto.request.PostSearchCriteria;
import org.daivu.blogsystem.dto.response.LikeResponse;
import org.daivu.blogsystem.dto.response.LikerResponse;
import org.daivu.blogsystem.dto.response.PageResponse;
import org.daivu.blogsystem.dto.response.PostResponse;
import org.springframework.data.domain.Pageable;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

public interface PostService {

    PostResponse createPost(PostRequest request, List<MultipartFile> files);

    PostResponse getPost(Long id);

    PageResponse<PostResponse> searchPosts(PostSearchCriteria criteria, Pageable pageable);

    PostResponse updatePost(Long id, PostRequest request);

    void deletePost(Long id);

    LikeResponse likePost(Long id);

    LikeResponse unlikePost(Long id);

    PageResponse<LikerResponse> getLikers(Long postId, Pageable pageable);
}
