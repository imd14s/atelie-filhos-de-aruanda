package com.atelie.ecommerce.application.mapper;

import java.util.Collections;
import java.util.stream.Collectors;

import com.atelie.ecommerce.domain.subscription.model.SubscriptionPlan;
import com.atelie.ecommerce.infrastructure.persistence.subscription.entity.SubscriptionPlanEntity;

public class SubscriptionPlanMapper {

	public static SubscriptionPlan toDomain(SubscriptionPlanEntity entity) {
		if (entity == null)
			return null;

		SubscriptionPlan.SubscriptionPlanBuilder builder = SubscriptionPlan.builder().id(entity.getId())
				.title(entity.getTitle()).type(entity.getType()).description(entity.getDescription())
				.detailedDescription(entity.getDetailedDescription()).imageUrl(entity.getImageUrl())
				.basePrice(entity.getBasePrice()).minProducts(entity.getMinProducts())
				.maxProducts(entity.getMaxProducts()).isCouponPack(entity.getIsCouponPack())
				.couponBundleCount(entity.getCouponBundleCount())
				.couponDiscountPercentage(entity.getCouponDiscountPercentage())
				.couponValidityDays(entity.getCouponValidityDays()).active(entity.getActive())
				.createdAt(entity.getCreatedAt()).updatedAt(entity.getUpdatedAt());

		if (entity.getFrequencyRules() != null) {
			builder.frequencyRules(entity.getFrequencyRules().stream()
					.map(rule -> SubscriptionPlan.SubscriptionFrequencyRule.builder().id(rule.getId())
							.frequency(rule.getFrequency()).discountPercentage(rule.getDiscountPercentage()).build())
					.collect(Collectors.toList()));
		} else {
			builder.frequencyRules(Collections.emptyList());
		}

		if (entity.getProducts() != null) {
			builder.products(entity.getProducts().stream()
					.map(product -> SubscriptionPlan.SubscriptionPlanProduct.builder()
							.productId(product.getProduct() != null ? product.getProduct().getId() : null)
							.productName(product.getProduct() != null ? product.getProduct().getName() : null).price(product.getPrice())
							.quantity(product.getQuantity()).build())
					.collect(Collectors.toList()));
		} else {
			builder.products(Collections.emptyList());
		}

		return builder.build();
	}
}
