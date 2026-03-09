package com.atelie.ecommerce.infrastructure.persistence.cart;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;
import java.util.UUID;

public interface CartRepository extends JpaRepository<CartEntity, UUID> {
    Optional<CartEntity> findByUserId(UUID userId);

    void deleteByUserId(UUID userId);

    @org.springframework.data.jpa.repository.Query("SELECT COUNT(c) FROM CartEntity c WHERE c.createdAt >= :since")
    long countByCreatedAtAfter(java.time.LocalDateTime since);
}
