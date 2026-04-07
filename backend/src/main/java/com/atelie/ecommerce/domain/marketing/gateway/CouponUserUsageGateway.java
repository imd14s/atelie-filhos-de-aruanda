package com.atelie.ecommerce.domain.marketing.gateway;

import java.util.UUID;

public interface CouponUserUsageGateway {
    int getUsageCount(UUID couponId, UUID userId);
    void incrementUsage(UUID couponId, UUID userId);
    void decrementUsage(UUID couponId, UUID userId);
}