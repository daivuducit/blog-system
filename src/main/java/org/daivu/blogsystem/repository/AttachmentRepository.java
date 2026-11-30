package org.daivu.blogsystem.repository;

import org.daivu.blogsystem.entity.Attachment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface AttachmentRepository extends JpaRepository<Attachment, Long> {

    long countByPostId(Long postId);

    @Query("select a from Attachment a where a.id = :id and a.post.author.deletedAt is null")
    Optional<Attachment> findActiveById(@Param("id") Long id);
}
