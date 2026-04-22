package com.atelie.ecommerce.domain.marketing.gateway;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.atelie.ecommerce.domain.marketing.model.Coupon;

public interface CouponGateway {
	org.springframework.data.domain.Page<Coupon> findAll(org.springframework.data.domain.Pageable pageable);

	List<Coupon> findAll();

	List<Coupon> findAll(org.springframework.data.domain.Sort sort);

Optional<Coupon> findById(UUID identifier);

Optional<Coupon> findByCode(String code);

List<Coupon> findMyCoupons(UUID userId);

org.springframework.data.domain.Page<Coupon> findMyCoupons(UUID userId,
org.springframework.data.domain.Pageable pageable);

Coupon saveEntity(Coupon coupon);

void deleteById(UUID identifier);

boolean existsById(UUID identifier);

	void deleteAll();
}
