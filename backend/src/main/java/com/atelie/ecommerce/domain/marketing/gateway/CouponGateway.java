package com.atelie.ecommerce.domain.marketing.gateway;

import com.atelie.ecommerce.domain.marketing.model.Coupon;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CouponGateway {
    org.springframework.data.domain.Page<Coupon> findAll(org.springframework.data.domain.Pageable pageable);
    java.util.List<Coupon> findAll();
    java.util.List<Coupon> findAll(org.springframework.data.domain.Sort sort);
    java.util.Optional<Coupon> findById(java.util.UUID id);
    java.util.Optional<Coupon> findByCode(String code);
    java.util.List<Coupon> findMyCoupons(java.util.UUID userId);
    org.springframework.data.domain.Page<Coupon> findMyCoupons(java.util.UUID userId, org.springframework.data.domain.Pageable pageable);
    Coupon save(Coupon coupon);
    void deleteById(java.util.UUID id);
    boolean existsById(UUID id);
    void deleteAll();
}
