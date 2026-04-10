package com.atelie.ecommerce.infrastructure.persistence.blog;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface SpringBlogPostRepository extends JpaRepository<BlogPostEntity, UUID> {
    Optional<BlogPostEntity> findBySlug(String slug);
    
    List<BlogPostEntity> findByActive(boolean active);
    Page<BlogPostEntity> findByActive(boolean active, Pageable pageable);
    
    List<BlogPostEntity> findByCategoryId(UUID categoryId);
    Page<BlogPostEntity> findByCategoryId(UUID categoryId, Pageable pageable);
    
    List<BlogPostEntity> findByCategoryIdAndActive(UUID categoryId, boolean active);
    Page<BlogPostEntity> findByCategoryIdAndActive(UUID categoryId, boolean active, Pageable pageable);
}
