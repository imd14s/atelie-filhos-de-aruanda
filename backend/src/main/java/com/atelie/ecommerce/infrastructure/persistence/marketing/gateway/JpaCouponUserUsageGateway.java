package com.atelie.ecommerce.infrastructure.persistence.marketing.gateway;

import java.util.UUID;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import com.atelie.ecommerce.domain.marketing.gateway.CouponUserUsageGateway;
import com.atelie.ecommerce.infrastructure.persistence.marketing.JpaCouponUsageRepository;
import com.atelie.ecommerce.infrastructure.persistence.marketing.entity.CouponEntity;
import com.atelie.ecommerce.infrastructure.persistence.marketing.entity.CouponUsageEntity;

@Component
@RequiredArgsConstructor
public class JpaCouponUserUsageGateway implements CouponUserUsageGateway {

    private final JpaCouponUsageRepository couponUsageRepository;

    @Override
    public int getUsageCount(UUID couponId, UUID userId) {
        return (int) couponUsageRepository.countByCouponIdAndUserId(couponId, userId);
    }

    @Override
    public void incrementUsage(UUID couponId, UUID userId) {
        CouponUsageEntity usage = CouponUsageEntity.builder()
                .userId(userId)
                .build();
        
        if (couponId != null) {
            CouponEntity coupon = CouponEntity.builder().id(couponId).build();
            usage.setCoupon(coupon);
        }
        
        couponUsageRepository.save(usage);
    }

    @Override
    public void decrementUsage(UUID couponId, UUID userId) {
        CouponUsageEntity usage = couponUsageRepository.findFirstByCouponIdAndUserId(couponId, userId);
        if (usage != null) {
            couponUsageRepository.delete(usage);
        }
    }
}