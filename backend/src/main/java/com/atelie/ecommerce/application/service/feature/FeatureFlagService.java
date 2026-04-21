package com.atelie.ecommerce.application.service.feature;

import java.util.List;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.atelie.ecommerce.domain.feature.gateway.FeatureFlagGateway;
import com.atelie.ecommerce.domain.feature.model.FeatureFlag;

@Service
@RequiredArgsConstructor
public class FeatureFlagService {

    private final FeatureFlagGateway featureFlagGateway;

    @Transactional(readOnly = true)
    public List<FeatureFlag> listAll() {
        return featureFlagGateway.findAll();
    }

    @Transactional(readOnly = true)
    public Page<FeatureFlag> listAll(Pageable pageable) {
        return featureFlagGateway.findAll(pageable);
    }

    @Transactional
    public FeatureFlag createOrUpdate(String flagKey, boolean enabled, String valueJson) {
        // Validation could be added here
        
        FeatureFlag flag = FeatureFlag.builder()
                .flagKey(flagKey)
                .enabled(enabled)
                .valueJson(valueJson)
                .build();
                
        return featureFlagGateway.save(flag);
    }
}
