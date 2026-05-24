package com.atelie.ecommerce.infrastructure.persistence.affiliate.gateway;

import java.time.LocalDateTime;
import java.util.UUID;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Component;

import com.atelie.ecommerce.domain.affiliate.gateway.AffiliateCouponUsageGateway;
import com.atelie.ecommerce.infrastructure.persistence.affiliate.entity.AffiliateCouponUsageEntity;
import com.atelie.ecommerce.infrastructure.persistence.affiliate.repository.JpaAffiliateCouponUsageRepository;

/**
 * JPA implementation of {@link AffiliateCouponUsageGateway}.
 * Persists affiliate coupon usage records in the {@code affiliate_coupon_usages} table.
 */
@Component
@RequiredArgsConstructor
public class JpaAffiliateCouponUsageGateway implements AffiliateCouponUsageGateway {

private final JpaAffiliateCouponUsageRepository repository;

@Override
public int getUsageCount(UUID affiliateCouponId, UUID userId) {
return (int) repository.countByAffiliateCouponIdAndUserId(affiliateCouponId, userId);
}

@Override
public void incrementUsage(UUID affiliateCouponId, UUID userId, UUID orderId) {
AffiliateCouponUsageEntity usage = AffiliateCouponUsageEntity.builder()
.id(UUID.randomUUID())
.affiliateCouponId(affiliateCouponId)
.userId(userId)
.orderId(orderId)
.usedAt(LocalDateTime.now())
.build();
repository.save(usage);
}

@Override
public void decrementUsage(UUID affiliateCouponId, UUID userId) {
AffiliateCouponUsageEntity usage = repository
.findFirstByAffiliateCouponIdAndUserId(affiliateCouponId, userId);
if (usage != null) {
repository.delete(usage);
}
}
}
