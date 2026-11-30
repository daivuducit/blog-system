package org.daivu.blogsystem.repository;

import org.daivu.blogsystem.entity.PostLike;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;

@Repository
public interface PostLikeRepository extends JpaRepository<PostLike, Long> {

    boolean existsByPostIdAndUserId(Long postId, Long userId);

    @Query("select count(pl) from PostLike pl where pl.post.id = :postId and pl.user.deletedAt is null")
    long countByPostId(@Param("postId") Long postId);

    @Modifying
    @Query("delete from PostLike pl where pl.post.id = :postId and pl.user.id = :userId")
    int deleteByPostIdAndUserId(@Param("postId") Long postId, @Param("userId") Long userId);

    @Query("select pl.post.id as postId, count(pl) as total "
            + "from PostLike pl where pl.post.id in :postIds and pl.user.deletedAt is null "
            + "group by pl.post.id")
    List<LikeCount> countByPostIds(@Param("postIds") Collection<Long> postIds);

    @Query("select pl.post.id from PostLike pl where pl.user.id = :userId and pl.post.id in :postIds")
    List<Long> findLikedPostIds(@Param("userId") Long userId, @Param("postIds") Collection<Long> postIds);

    @EntityGraph(attributePaths = "user")
    Page<PostLike> findByPostIdAndUserDeletedAtIsNull(Long postId, Pageable pageable);

    interface LikeCount {
        Long getPostId();

        Long getTotal();
    }
}
