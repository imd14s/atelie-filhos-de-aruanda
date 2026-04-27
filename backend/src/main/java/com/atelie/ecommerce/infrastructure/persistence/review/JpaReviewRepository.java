package com.atelie.ecommerce.infrastructure.persistence.review;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
public interface JpaReviewRepository extends JpaRepository<ReviewEntity, UUID> {
	@org.springframework.data.jpa.repository.EntityGraph(attributePaths = {"user", "product", "media"})
	@Query("SELECT r FROM ReviewEntity r WHERE r.product.id = :productId")
	org.springframework.data.domain.Page<ReviewEntity> findByProductId(@org.springframework.data.repository.query.Param("productId") UUID productId,
			org.springframework.data.domain.Pageable pageable);

	@org.springframework.data.jpa.repository.EntityGraph(attributePaths = {"user", "product", "media"})
	@Query("SELECT r FROM ReviewEntity r WHERE r.product.id = :productId")
	List<ReviewEntity> findByProductId(@org.springframework.data.repository.query.Param("productId") UUID productId);

	@org.springframework.data.jpa.repository.EntityGraph(attributePaths = {"user", "product", "media"})
	@Query("SELECT r FROM ReviewEntity r WHERE r.product.id = :productId AND r.status = :status")
	List<ReviewEntity> findByProductIdAndStatus(@org.springframework.data.repository.query.Param("productId") UUID productId, @org.springframework.data.repository.query.Param("status") String status);

	@org.springframework.data.jpa.repository.EntityGraph(attributePaths = {"user", "product", "media"})
	@Query("SELECT r FROM ReviewEntity r WHERE r.user.id = :userId AND r.product.id = :productId")
	List<ReviewEntity> findByUserIdAndProductId(@org.springframework.data.repository.query.Param("userId") UUID userId, @org.springframework.data.repository.query.Param("productId") UUID productId);

	@Modifying
	@Transactional
	@Query("DELETE FROM ReviewEntity r WHERE r.user.id = :userId")
	void deleteByUserId(UUID userId);

	@org.springframework.data.jpa.repository.EntityGraph(attributePaths = {"user", "product", "media"})
	@Query("SELECT r FROM ReviewEntity r WHERE r.user.id = :userId AND r.orderId = :orderId AND r.product.id = :productId")
	List<ReviewEntity> findByUserIdAndOrderIdAndProductId(@org.springframework.data.repository.query.Param("userId") UUID userId, @org.springframework.data.repository.query.Param("orderId") UUID orderId, @org.springframework.data.repository.query.Param("productId") UUID productId);

	@Query("SELECT COUNT(r) > 0 FROM ReviewEntity r WHERE r.user.id = :userId AND r.orderId = :orderId AND r.product.id = :productId")
	boolean existsByUserIdAndOrderIdAndProductId(@org.springframework.data.repository.query.Param("userId") UUID userId, @org.springframework.data.repository.query.Param("orderId") UUID orderId, @org.springframework.data.repository.query.Param("productId") UUID productId);

	@org.springframework.data.jpa.repository.EntityGraph(attributePaths = {"user", "product", "media"})
	@Query("SELECT r FROM ReviewEntity r WHERE r.user.id = :userId")
	List<ReviewEntity> findByUserId(@org.springframework.data.repository.query.Param("userId") UUID userId);

	@org.springframework.data.jpa.repository.EntityGraph(attributePaths = {"user", "product", "media"})
	@Query("SELECT r FROM ReviewEntity r WHERE r.user.id = :userId")
	org.springframework.data.domain.Page<ReviewEntity> findByUserId(@org.springframework.data.repository.query.Param("userId") UUID userId,
			org.springframework.data.domain.Pageable pageable);

	@Override
	@org.springframework.data.jpa.repository.EntityGraph(attributePaths = {"user", "product", "media"})
	List<ReviewEntity> findAll();

	@org.springframework.data.jpa.repository.EntityGraph(attributePaths = {"user", "product", "media"})
	@Query("SELECT r FROM ReviewEntity r WHERE " +
		   "(:status = 'all') OR " +
		   "(:status = 'pending' AND r.status = 'PENDING') OR " +
		   "(:status = 'replied' AND r.status = 'APPROVED')")
	org.springframework.data.domain.Page<ReviewEntity> findAllWithFilter(
		@org.springframework.data.repository.query.Param("status") String status, 
		org.springframework.data.domain.Pageable pageable);
}
