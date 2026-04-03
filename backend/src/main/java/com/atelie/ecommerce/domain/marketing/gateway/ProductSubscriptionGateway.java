package com.atelie.ecommerce.domain.marketing.gateway;

import com.atelie.ecommerce.domain.marketing.model.ProductSubscription;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ProductSubscriptionGateway {
    ProductSubscription save(ProductSubscription subscription);
    Optional<ProductSubscription> findById(UUID id);
    List<ProductSubscription> findByUserId(UUID userId);
    void delete(UUID userId, UUID productId);
    void deleteByUserId(UUID userId);
}
