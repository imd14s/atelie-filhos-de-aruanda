package com.atelie.ecommerce.infrastructure.persistence.marketing;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.atelie.ecommerce.infrastructure.persistence.marketing.entity.CouponUsageEntity;

@Repository
public interface JpaCouponUsageRepository extends JpaRepository<CouponUsageEntity, UUID> {
	@org.springframework.data.jpa.repository.Query("SELECT COUNT(u) FROM CouponUsageEntity u WHERE u.coupon.code = :code AND u.userId = :userId")
	long countByCouponCodeAndUserId(@org.springframework.data.repository.query.Param("code") String code, @org.springframework.data.repository.query.Param("userId") UUID userId);

	@org.springframework.data.jpa.repository.Query("SELECT COUNT(u) FROM CouponUsageEntity u WHERE u.coupon.id = :couponId AND u.userId = :userId")
	long countByCouponIdAndUserId(@org.springframework.data.repository.query.Param("couponId") UUID couponId, @org.springframework.data.repository.query.Param("userId") UUID userId);

	List<CouponUsageEntity> findByUserId(UUID userId);

	@org.springframework.data.jpa.repository.Query("SELECT u FROM CouponUsageEntity u WHERE u.coupon.id = :couponId AND u.userId = :userId")
	List<CouponUsageEntity> findByCouponIdAndUserId(@org.springframework.data.repository.query.Param("couponId") UUID couponId, @org.springframework.data.repository.query.Param("userId") UUID userId);

	default CouponUsageEntity findFirstByCouponIdAndUserId(UUID couponId, UUID userId) {
		List<CouponUsageEntity> results = findByCouponIdAndUserId(couponId, userId);
		return results.isEmpty() ? null : results.get(0);
	}
}
