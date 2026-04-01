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

    @org.springframework.data.jpa.repository.Query("SELECT p FROM BlogPostEntity p JOIN BlogCategoryEntity c ON p.categoryId = c.id WHERE c.slug = :slug AND (:activeOnly = false OR p.active = true)")
    List<BlogPostEntity> findByCategorySlug(@org.springframework.data.repository.query.Param("slug") String slug, @org.springframework.data.repository.query.Param("activeOnly") boolean activeOnly);
}
