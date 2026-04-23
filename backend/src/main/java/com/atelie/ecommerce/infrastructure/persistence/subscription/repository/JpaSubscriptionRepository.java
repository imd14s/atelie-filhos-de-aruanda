package com.atelie.ecommerce.infrastructure.persistence.subscription.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import com.atelie.ecommerce.infrastructure.persistence.subscription.entity.SubscriptionEntity;

@Repository
public interface JpaSubscriptionRepository extends JpaRepository<SubscriptionEntity, UUID> {
	@Query("SELECT s FROM SubscriptionEntity s WHERE s.user.id = :userId")
	List<SubscriptionEntity> findByUserId(@org.springframework.data.repository.query.Param("userId") UUID userId);

	List<SubscriptionEntity> findByStatus(String status);

	Optional<SubscriptionEntity> findByMercadoPagoSubscriptionId(String mpId);

	/**
	 * Finds all active subscriptions with user and address information for admin
	 * listing. Uses LEFT JOIN to include subscriptions without shipping address.
	 *
	 * @param pageable
	 *            pagination parameters
	 * @return page of subscription, user, and address tuples
	 */
	@Query("SELECT s, s.user, s.shippingAddress FROM SubscriptionEntity s " + "WHERE s.status = 'ACTIVE' "
			+ "ORDER BY s.createdAt DESC")
	Page<Object[]> findActiveSubscriptionsWithUserAndAddress(Pageable pageable);
}
