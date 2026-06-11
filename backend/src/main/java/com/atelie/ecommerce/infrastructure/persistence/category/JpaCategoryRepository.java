package com.atelie.ecommerce.infrastructure.persistence.category;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface JpaCategoryRepository extends JpaRepository<CategoryEntity, UUID> {

	/** Busca categoria por nome (case-insensitive). */
	Optional<CategoryEntity> findByNameIgnoreCase(String name);

	/** Verifica se existe categoria com o nome (case-insensitive). */
	boolean existsByNameIgnoreCase(String name);

	/** Busca categoria por slug. */
	Optional<CategoryEntity> findBySlug(String slug);

	/** Verifica se existe categoria com o slug. */
	boolean existsBySlug(String slug);
}
