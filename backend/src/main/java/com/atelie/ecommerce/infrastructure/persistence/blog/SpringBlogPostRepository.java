package com.atelie.ecommerce.infrastructure.persistence.blog;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface SpringBlogPostRepository extends JpaRepository<BlogPostEntity, UUID> {
    Optional<BlogPostEntity> findBySlug(String slug);
    boolean existsBySlug(String slug);
    boolean existsBySlugAndIdNot(String slug, UUID id);
    List<BlogPostEntity> findByActive(boolean active);
    List<BlogPostEntity> findByCategoryId(UUID categoryId);
    List<BlogPostEntity> findByCategoryIdAndActive(UUID categoryId, boolean active);
}
