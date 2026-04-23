package com.atelie.ecommerce.infrastructure.persistence.marketing;

import java.util.List;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import com.atelie.ecommerce.infrastructure.persistence.marketing.entity.ProductViewHistoryEntity;

@Repository
public interface JpaProductViewHistoryRepository
		extends
			JpaRepository<ProductViewHistoryEntity, ProductViewHistoryEntity.HistoryId> {

	@Modifying
	@Transactional
	@Query("DELETE FROM ProductViewHistoryEntity h WHERE h.user.id = :userId")
	void deleteByUserId(UUID userId);

	@Query("SELECT h FROM ProductViewHistoryEntity h WHERE h.user.id = :userId ORDER BY h.viewedAt DESC")
	List<ProductViewHistoryEntity> findByUserIdOrderByViewedAtDesc(@org.springframework.data.repository.query.Param("userId") UUID userId);

	@Query("SELECT h FROM ProductViewHistoryEntity h WHERE h.user.id = :userId ORDER BY h.viewedAt DESC")
	Page<ProductViewHistoryEntity> findByUserIdOrderByViewedAtDesc(@org.springframework.data.repository.query.Param("userId") UUID userId, Pageable pageable);

	@Query("SELECT COUNT(h) FROM ProductViewHistoryEntity h WHERE h.viewedAt >= :since")
	long countByViewedAtAfter(java.time.LocalDateTime since);
}
