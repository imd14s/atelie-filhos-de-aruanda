package com.atelie.ecommerce.domain.marketing.gateway;

import com.atelie.ecommerce.domain.marketing.model.AbandonedCartConfig;
import java.util.Optional;

public interface AbandonedCartGateway {
    Optional<AbandonedCartConfig> findFirst();
    AbandonedCartConfig save(AbandonedCartConfig config);
    void deleteAll();
}
