package com.atelie.ecommerce.infrastructure.persistence.blog;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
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
    Page<BlogPostEntity> findByActive(boolean active, Pageable pageable);
    
    List<BlogPostEntity> findByCategoryId(UUID categoryId);
    Page<BlogPostEntity> findByCategoryId(UUID categoryId, Pageable pageable);
    
    List<BlogPostEntity> findByCategoryIdAndActive(UUID categoryId, boolean active);
    Page<BlogPostEntity> findByCategoryIdAndActive(UUID categoryId, boolean active, Pageable pageable);

    @Query("SELECT p FROM BlogPostEntity p JOIN BlogCategoryEntity c ON p.categoryId = c.id WHERE c.slug = :slug AND (:activeOnly = false OR p.active = true)")
    Page<BlogPostEntity> findByCategorySlug(@Param("slug") String slug, @Param("activeOnly") boolean activeOnly, Pageable pageable);
}
