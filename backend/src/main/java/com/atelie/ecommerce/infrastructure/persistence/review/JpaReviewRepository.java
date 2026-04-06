package com.atelie.ecommerce.infrastructure.persistence.review;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;
import java.util.UUID;

@Repository
public interface JpaReviewRepository extends JpaRepository<ReviewEntity, UUID> {
    @org.springframework.data.jpa.repository.EntityGraph(attributePaths = { "user", "product", "media" })
    org.springframework.data.domain.Page<ReviewEntity> findByProductId(UUID productId, org.springframework.data.domain.Pageable pageable);

    @org.springframework.data.jpa.repository.EntityGraph(attributePaths = { "user", "product", "media" })
    List<ReviewEntity> findByProductId(UUID productId);

    @org.springframework.data.jpa.repository.EntityGraph(attributePaths = { "user", "product", "media" })
    List<ReviewEntity> findByProductIdAndStatus(UUID productId, String status);

    @org.springframework.data.jpa.repository.EntityGraph(attributePaths = { "user", "product", "media" })
    List<ReviewEntity> findByUserIdAndProductId(UUID userId, UUID productId);
    @Modifying
    @Transactional
    @Query("DELETE FROM ReviewEntity r WHERE r.user.id = :userId")
    void deleteByUserId(UUID userId);

    @org.springframework.data.jpa.repository.EntityGraph(attributePaths = { "user", "product", "media" })
    List<ReviewEntity> findByUserIdAndOrderIdAndProductId(UUID userId, UUID orderId, UUID productId);
    boolean existsByUserIdAndOrderIdAndProductId(UUID userId, UUID orderId, UUID productId);

    @org.springframework.data.jpa.repository.EntityGraph(attributePaths = { "user", "product", "media" })
    List<ReviewEntity> findByUserId(UUID userId);

    @org.springframework.data.jpa.repository.EntityGraph(attributePaths = { "user", "product", "media" })
    org.springframework.data.domain.Page<ReviewEntity> findByUserId(UUID userId, org.springframework.data.domain.Pageable pageable);

    @Override
    @org.springframework.data.jpa.repository.EntityGraph(attributePaths = { "user", "product", "media" })
    List<ReviewEntity> findAll();
}
