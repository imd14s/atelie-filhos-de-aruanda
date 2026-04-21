package com.atelie.ecommerce.domain.feature.gateway;

import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import com.atelie.ecommerce.domain.feature.model.FeatureFlag;

public interface FeatureFlagGateway {
    List<FeatureFlag> findAll();
    Page<FeatureFlag> findAll(Pageable pageable);
    Optional<FeatureFlag> findByKey(String flagKey);
    FeatureFlag save(FeatureFlag flag);
}
