package com.atelie.ecommerce.infrastructure.persistence.category.adapter;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Component;

import com.atelie.ecommerce.domain.catalog.model.Category;
import com.atelie.ecommerce.domain.catalog.repository.CategoryRepository;
import com.atelie.ecommerce.infrastructure.persistence.category.JpaCategoryRepository;
import com.atelie.ecommerce.infrastructure.persistence.category.mapper.CategoryPersistenceMapper;

@Component
@RequiredArgsConstructor
public class CategoryRepositoryAdapter implements CategoryRepository {

	private final JpaCategoryRepository jpaRepository;
	private final CategoryPersistenceMapper mapper;

	@Override
	public Category save(Category category) {
		return mapper.toDomain(jpaRepository.save(mapper.toEntity(category)));
	}

	@Override
	public Optional<Category> findById(UUID id) {
		return jpaRepository.findById(id).map(mapper::toDomain);
	}

	@Override
	public Optional<Category> findByNameIgnoreCase(String name) {
		return jpaRepository.findByNameIgnoreCase(name).map(mapper::toDomain);
	}

	@Override
	public Optional<Category> findBySlug(String slug) {
		return jpaRepository.findBySlug(slug).map(mapper::toDomain);
	}

	@Override
	public boolean existsBySlug(String slug) {
		return jpaRepository.existsBySlug(slug);
	}

	@Override
	public List<Category> findAll() {
		return mapper.toDomainList(jpaRepository.findAll());
	}

	@Override
	public org.springframework.data.domain.Page<Category> findAll(org.springframework.data.domain.Pageable pageable) {
		return jpaRepository.findAll(pageable).map(mapper::toDomain);
	}

	@Override
	public void delete(Category category) {
		jpaRepository.delete(mapper.toEntity(category));
	}

	@Override
	public boolean existsByNameIgnoreCase(String name) {
		return jpaRepository.existsByNameIgnoreCase(name);
	}

	@Override
	public void flush() {
		jpaRepository.flush();
	}
}
