package com.atelie.ecommerce.application.service.feature;

import com.atelie.ecommerce.domain.feature.gateway.FeatureFlagGateway;
import com.atelie.ecommerce.domain.feature.model.FeatureFlag;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class FeatureFlagService {

    private final FeatureFlagGateway featureFlagGateway;

    @Transactional(readOnly = true)
    public List<FeatureFlag> listAll() {
        return featureFlagGateway.findAll();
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
