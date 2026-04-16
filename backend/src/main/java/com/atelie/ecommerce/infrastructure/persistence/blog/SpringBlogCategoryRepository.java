package com.atelie.ecommerce.infrastructure.persistence.blog;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

import com.atelie.ecommerce.infrastructure.persistence.blog.BlogCategoryEntity;

@Repository
public interface SpringBlogCategoryRepository extends JpaRepository<BlogCategoryEntity, UUID> {
    List<BlogCategoryEntity> findByActive(boolean active);
    Page<BlogCategoryEntity> findByActive(boolean active, Pageable pageable);
    List<BlogCategoryEntity> findByParentId(UUID parentId);
    List<BlogCategoryEntity> findByParentIdAndActive(UUID parentId, boolean active);
}
