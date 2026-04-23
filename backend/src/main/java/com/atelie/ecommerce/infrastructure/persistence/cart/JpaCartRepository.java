package com.atelie.ecommerce.infrastructure.persistence.cart;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

public interface JpaCartRepository extends JpaRepository<CartEntity, UUID> {
	@org.springframework.data.jpa.repository.EntityGraph(attributePaths = {"items", "items.product", "items.variant"})
	@org.springframework.data.jpa.repository.Query("SELECT c FROM CartEntity c WHERE c.user.id = :userId")
	Optional<CartEntity> findDistinctByUserId(@org.springframework.data.repository.query.Param("userId") UUID userId);

	default Optional<CartEntity> findByUserId(UUID userId) {
		return findDistinctByUserId(userId);
	}

	@org.springframework.data.jpa.repository.Modifying
	@org.springframework.data.jpa.repository.Query("DELETE FROM CartEntity c WHERE c.user.id = :userId")
	void deleteByUserId(@org.springframework.data.repository.query.Param("userId") UUID userId);

	@org.springframework.data.jpa.repository.Query("SELECT COUNT(c) FROM CartEntity c WHERE c.createdAt >= :since")
	long countByCreatedAtAfter(java.time.LocalDateTime since);
}
