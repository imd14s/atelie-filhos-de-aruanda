package com.atelie.ecommerce.infrastructure.persistence.cart;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.atelie.ecommerce.infrastructure.persistence.cart.CartEntity;

public interface JpaCartRepository extends JpaRepository<CartEntity, UUID> {
    @org.springframework.data.jpa.repository.EntityGraph(attributePaths = { "items", "items.product", "items.variant" })
    Optional<CartEntity> findDistinctByUserId(UUID userId);

    default Optional<CartEntity> findByUserId(UUID userId) {
        return findDistinctByUserId(userId);
    }

    void deleteByUserId(UUID userId);

    @org.springframework.data.jpa.repository.Query("SELECT COUNT(c) FROM CartEntity c WHERE c.createdAt >= :since")
    long countByCreatedAtAfter(java.time.LocalDateTime since);
}
