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

import com.atelie.ecommerce.infrastructure.persistence.marketing.entity.ProductQuestionEntity;

@Repository
public interface JpaProductQuestionRepository extends JpaRepository<ProductQuestionEntity, UUID> {
	@Modifying
	@Transactional
	@Query("DELETE FROM ProductQuestionEntity q WHERE q.user.id = :userId")
	void deleteByUserId(UUID userId);

	@Query("SELECT q FROM ProductQuestionEntity q WHERE q.user.id = :userId")
	List<ProductQuestionEntity> findByUserId(@org.springframework.data.repository.query.Param("userId") UUID userId);

	@Query("SELECT q FROM ProductQuestionEntity q WHERE q.product.id = :productId")
	List<ProductQuestionEntity> findByProductId(@org.springframework.data.repository.query.Param("productId") UUID productId);

	@Query("SELECT q FROM ProductQuestionEntity q WHERE q.user.id = :userId")
	Page<ProductQuestionEntity> findByUserId(@org.springframework.data.repository.query.Param("userId") UUID userId, Pageable pageable);

	@Query("SELECT q FROM ProductQuestionEntity q WHERE q.product.id = :productId")
	Page<ProductQuestionEntity> findByProductId(@org.springframework.data.repository.query.Param("productId") UUID productId, Pageable pageable);
}
