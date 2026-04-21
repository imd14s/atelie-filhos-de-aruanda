package com.atelie.ecommerce.application.mapper;

import java.util.Collections;
import java.util.stream.Collectors;

import com.atelie.ecommerce.domain.subscription.model.SubscriptionPlan;
import com.atelie.ecommerce.infrastructure.persistence.subscription.entity.SubscriptionPlanEntity;

public class SubscriptionPlanMapper {

    public static SubscriptionPlan toDomain(SubscriptionPlanEntity entity) {
        if (entity == null) return null;
        
        SubscriptionPlan.SubscriptionPlanBuilder builder = SubscriptionPlan.builder()
                .id(entity.getId())
                .name(entity.getName())
                .type(entity.getType())
                .description(entity.getDescription())
                .detailedDescription(entity.getDetailedDescription())
                .imageUrl(entity.getImageUrl())
                .basePrice(entity.getBasePrice())
                .minProducts(entity.getMinProducts())
                .maxProducts(entity.getMaxProducts())
                .isCouponPack(entity.getIsCouponPack())
                .couponBundleCount(entity.getCouponBundleCount())
                .couponDiscountPercentage(entity.getCouponDiscountPercentage())
                .couponValidityDays(entity.getCouponValidityDays())
                .active(entity.getActive())
                .createdAt(entity.getCreatedAt())
                .updatedAt(entity.getUpdatedAt());

        if (entity.getFrequencyRules() != null) {
            builder.frequencyRules(entity.getFrequencyRules().stream()
                    .map(r -> SubscriptionPlan.SubscriptionFrequencyRule.builder()
                            .id(r.getId())
                            .frequency(r.getFrequency())
                            .discountPercentage(r.getDiscountPercentage())
                            .build())
                    .collect(Collectors.toList()));
        } else {
            builder.frequencyRules(Collections.emptyList());
        }

        if (entity.getProducts() != null) {
            builder.products(entity.getProducts().stream()
                    .map(p -> SubscriptionPlan.SubscriptionPlanProduct.builder()
                            .productId(p.getProduct() != null ? p.getProduct().getId() : null)
                            .productName(p.getProduct() != null ? p.getProduct().getName() : null)
                            .price(p.getPrice())
                            .quantity(p.getQuantity())
                            .build())
                    .collect(Collectors.toList()));
        } else {
            builder.products(Collections.emptyList());
        }

        return builder.build();
    }
}
