package com.atelie.ecommerce.domain.marketing.gateway;

import java.util.Optional;

import com.atelie.ecommerce.domain.marketing.model.AbandonedCartConfig;

public interface AbandonedCartGateway {
    Optional<AbandonedCartConfig> findFirst();
    AbandonedCartConfig save(AbandonedCartConfig config);
    void deleteAll();
}
