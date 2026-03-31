package com.atelie.ecommerce.infrastructure.persistence.blog;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface SpringBlogCommentRepository extends JpaRepository<BlogCommentEntity, UUID> {
    List<BlogCommentEntity> findByPostId(UUID postId);
    List<BlogCommentEntity> findByPostIdAndStatusOrderByCreatedAtDesc(UUID postId, String status);
    List<BlogCommentEntity> findByStatusOrderByCreatedAtDesc(String status);
    List<BlogCommentEntity> findAllByOrderByCreatedAtDesc();
}
