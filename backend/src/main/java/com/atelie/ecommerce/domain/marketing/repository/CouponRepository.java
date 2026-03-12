package com.atelie.ecommerce.domain.marketing.repository;

import com.atelie.ecommerce.domain.marketing.model.Coupon;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CouponRepository {
    List<Coupon> findAll();
    List<Coupon> findAll(org.springframework.data.domain.Sort sort);
    Optional<Coupon> findById(UUID id);
    Optional<Coupon> findByCode(String code);
    List<Coupon> findMyCoupons(UUID userId);
    Coupon save(Coupon coupon);
    void deleteById(UUID id);
    boolean existsById(UUID id);
    void deleteAll();
}
