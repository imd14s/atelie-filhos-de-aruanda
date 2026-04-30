package com.atelie.ecommerce.infrastructure.persistence.subscription.gateway;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Component;

import com.atelie.ecommerce.domain.subscription.gateway.SubscriptionPlanGateway;
import com.atelie.ecommerce.domain.subscription.model.SubscriptionPlan;
import com.atelie.ecommerce.infrastructure.persistence.product.entity.ProductEntity;
import com.atelie.ecommerce.infrastructure.persistence.subscription.entity.SubscriptionFrequencyRuleEntity;
import com.atelie.ecommerce.infrastructure.persistence.subscription.entity.SubscriptionPlanEntity;
import com.atelie.ecommerce.infrastructure.persistence.subscription.entity.SubscriptionPlanProductEntity;
import com.atelie.ecommerce.infrastructure.persistence.subscription.repository.JpaSubscriptionPlanRepository;

@Component
@RequiredArgsConstructor
public class JpaSubscriptionPlanGateway implements SubscriptionPlanGateway {

	private final JpaSubscriptionPlanRepository repository;

	@Override
	public Optional<SubscriptionPlan> findById(UUID subscriptionPlanId) {
		return repository.findById(subscriptionPlanId).map(this::toDomain);
	}

	@Override
	public List<SubscriptionPlan> findAll() {
		return repository.findAll().stream().map(this::toDomain).collect(Collectors.toList());
	}

	@Override
	public List<SubscriptionPlan> findActive() {
		return repository.findByActiveTrue().stream().map(this::toDomain).collect(Collectors.toList());
	}

	@Override
	public SubscriptionPlan save(SubscriptionPlan plan) {
		SubscriptionPlanEntity entity = toEntity(plan);
		SubscriptionPlanEntity saved = repository.save(entity);
		return toDomain(saved);
	}

	@Override
	public void deleteById(UUID subscriptionPlanId) {
		repository.deleteById(subscriptionPlanId);
	}

	private SubscriptionPlan toDomain(SubscriptionPlanEntity entity) {
		if (entity == null)
			return null;

		return SubscriptionPlan.builder().id(entity.getId()).name(entity.getName()).type(entity.getType())
				.description(entity.getDescription()).detailedDescription(entity.getDetailedDescription())
				.imageUrl(entity.getImageUrl()).basePrice(entity.getBasePrice()).minProducts(entity.getMinProducts())
				.maxProducts(entity.getMaxProducts()).isCouponPack(entity.getIsCouponPack())
				.couponBundleCount(entity.getCouponBundleCount())
				.couponDiscountPercentage(entity.getCouponDiscountPercentage())
				.couponValidityDays(entity.getCouponValidityDays()).active(entity.getActive())
				.createdAt(entity.getCreatedAt()).updatedAt(entity.getUpdatedAt())
				.frequencyRules(entity.getFrequencyRules() != null
            ? entity.getFrequencyRules().stream()
                .map(frequencyRule -> SubscriptionPlan.SubscriptionFrequencyRule.builder().id(frequencyRule.getId())
                    .frequency(frequencyRule.getFrequency()).discountPercentage(frequencyRule.getDiscountPercentage())
                    .build())
                .collect(Collectors.toList())
						: new ArrayList<>())
        .products(entity.getProducts() != null
            ? entity.getProducts().stream()
                .map(subscriptionPlan -> SubscriptionPlan.SubscriptionPlanProduct.builder()
                    .productId(subscriptionPlan.getProduct().getId()).productName(subscriptionPlan.getProduct().getTitle())
                    .quantity(subscriptionPlan.getQuantity()).build())
            .collect(Collectors.toList())
						: new ArrayList<SubscriptionPlan.SubscriptionPlanProduct>())
				.build();
	}

	private SubscriptionPlanEntity toEntity(SubscriptionPlan plan) {
		if (plan == null)
			return null;

		SubscriptionPlanEntity entity = SubscriptionPlanEntity.builder().id(plan.getId()).name(plan.getName())
				.type(plan.getType()).description(plan.getDescription())
				.detailedDescription(plan.getDetailedDescription()).imageUrl(plan.getImageUrl())
				.basePrice(plan.getBasePrice()).minProducts(plan.getMinProducts()).maxProducts(plan.getMaxProducts())
				.isCouponPack(plan.getIsCouponPack()).couponBundleCount(plan.getCouponBundleCount())
				.couponDiscountPercentage(plan.getCouponDiscountPercentage())
				.couponValidityDays(plan.getCouponValidityDays()).active(plan.getActive())
				.createdAt(plan.getCreatedAt()).updatedAt(plan.getUpdatedAt()).build();

		if (plan.getFrequencyRules() != null) {
            entity.setFrequencyRules(plan.getFrequencyRules().stream()
                .map(frequencyRule -> SubscriptionFrequencyRuleEntity.builder().id(frequencyRule.getId()).frequency(frequencyRule.getFrequency())
                    .discountPercentage(frequencyRule.getDiscountPercentage()).plan(entity).build())
                .collect(Collectors.toList()));
		}

    if (plan.getProducts() != null) {
      entity.setProducts(plan.getProducts().stream()
          .map(subscriptionPlan -> SubscriptionPlanProductEntity.builder()
              .product(ProductEntity.builder().id(subscriptionPlan.getProductId()).build()).quantity(subscriptionPlan.getQuantity())
              .plan(entity).build())
					.collect(Collectors.toList()));
		}

		return entity;
	}
}
