package com.atelie.ecommerce.infrastructure.persistence.blog;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface SpringBlogCategoryRepository extends JpaRepository<BlogCategoryEntity, UUID> {
    Optional<BlogCategoryEntity> findBySlug(String slug);
    boolean existsBySlug(String slug);
    boolean existsBySlugAndIdNot(String slug, UUID id);
    List<BlogCategoryEntity> findByActive(boolean active);
    List<BlogCategoryEntity> findByParentId(UUID parentId);
    List<BlogCategoryEntity> findByParentIdAndActive(UUID parentId, boolean active);
}
