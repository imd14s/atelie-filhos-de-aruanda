package com.atelie.ecommerce.domain.feature.gateway;

import com.atelie.ecommerce.domain.feature.model.FeatureFlag;
import java.util.List;
import java.util.Optional;

public interface FeatureFlagGateway {
    List<FeatureFlag> findAll();
    Optional<FeatureFlag> findByKey(String flagKey);
    FeatureFlag save(FeatureFlag flag);
}
