package com.atelie.ecommerce.infrastructure.persistence.blog;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface SpringBlogCategoryRepository extends JpaRepository<BlogCategoryEntity, UUID> {
	List<BlogCategoryEntity> findByActive(boolean active);

	Page<BlogCategoryEntity> findByActive(boolean active, Pageable pageable);

	List<BlogCategoryEntity> findByParentId(UUID parentId);

	List<BlogCategoryEntity> findByParentIdAndActive(UUID parentId, boolean active);

	Optional<BlogCategoryEntity> findBySlug(String slug);
}
