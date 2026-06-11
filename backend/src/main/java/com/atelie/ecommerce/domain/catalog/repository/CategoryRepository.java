package com.atelie.ecommerce.domain.catalog.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.atelie.ecommerce.domain.catalog.model.Category;

public interface CategoryRepository {
	Category save(Category category);

	Optional<Category> findById(UUID id);

	Optional<Category> findByNameIgnoreCase(String name);

	Optional<Category> findBySlug(String slug);

	boolean existsBySlug(String slug);

	List<Category> findAll();

	org.springframework.data.domain.Page<Category> findAll(org.springframework.data.domain.Pageable pageable);

	void delete(Category category);

	boolean existsByNameIgnoreCase(String name);

	void flush();
}
