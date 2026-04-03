package com.atelie.ecommerce.infrastructure.persistence.blog;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface SpringBlogCommentRepository extends JpaRepository<BlogCommentEntity, UUID> {
    Page<BlogCommentEntity> findByPostId(UUID postId, Pageable pageable);
    Page<BlogCommentEntity> findByPostIdAndStatusOrderByCreatedAtDesc(UUID postId, String status, Pageable pageable);
    Page<BlogCommentEntity> findByStatusOrderByCreatedAtDesc(String status, Pageable pageable);
    Page<BlogCommentEntity> findAllByOrderByCreatedAtDesc(Pageable pageable);
    
    // Versões sem paginação se forem necessárias em algum lugar interno
    List<BlogCommentEntity> findByPostId(UUID postId);
}
