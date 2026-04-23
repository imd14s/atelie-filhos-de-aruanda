package com.atelie.ecommerce.infrastructure.persistence.marketing;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import com.atelie.ecommerce.infrastructure.persistence.marketing.entity.ProductSubscriptionEntity;

@Repository
public interface JpaProductSubscriptionRepository extends JpaRepository<ProductSubscriptionEntity, UUID> {

	@Modifying
	@Transactional
	@Query("DELETE FROM ProductSubscriptionEntity s WHERE s.user.id = :userId")
	void deleteByUserId(UUID userId);

	@Query("SELECT s FROM ProductSubscriptionEntity s WHERE s.user.id = :userId")
	List<ProductSubscriptionEntity> findByUserId(@org.springframework.data.repository.query.Param("userId") UUID userId);
}
