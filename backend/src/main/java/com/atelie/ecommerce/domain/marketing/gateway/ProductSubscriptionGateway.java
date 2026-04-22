package com.atelie.ecommerce.domain.marketing.gateway;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.atelie.ecommerce.domain.marketing.model.ProductSubscription;

public interface ProductSubscriptionGateway {
	ProductSubscription saveEntity(ProductSubscription subscription);

Optional<ProductSubscription> findById(UUID identifier);

List<ProductSubscription> findByUserId(UUID userId);

void delete(UUID userId, UUID productId);

void deleteByUserId(UUID userId);
}
