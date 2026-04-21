package com.atelie.ecommerce.infrastructure.persistence.feature;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Component;

import com.atelie.ecommerce.domain.feature.gateway.FeatureFlagGateway;
import com.atelie.ecommerce.domain.feature.model.FeatureFlag;

@Component
@RequiredArgsConstructor
public class FeatureFlagPersistenceGateway implements FeatureFlagGateway {

    private final JpaFeatureFlagRepository repository;

    @Override
    public List<FeatureFlag> findAll() {
        return repository.findAll().stream()
                .map(this::toDomain)
                .collect(Collectors.toList());
    }

    @Override
    public Page<FeatureFlag> findAll(Pageable pageable) {
        return repository.findAll(pageable).map(this::toDomain);
    }

    @Override
    public Optional<FeatureFlag> findByKey(String flagKey) {
        return repository.findByFlagKey(flagKey)
                .map(this::toDomain);
    }

    @Override
    public FeatureFlag save(FeatureFlag flag) {
        FeatureFlagEntity entity = repository.findByFlagKey(flag.getFlagKey())
                .orElse(new FeatureFlagEntity());
        
        entity.setFlagKey(flag.getFlagKey());
        entity.setEnabled(flag.isEnabled());
        entity.setValueJson(flag.getValueJson());
        
        return toDomain(repository.save(entity));
    }

    private FeatureFlag toDomain(FeatureFlagEntity entity) {
        return FeatureFlag.builder()
                .id(entity.getId())
                .flagKey(entity.getFlagKey())
                .enabled(entity.isEnabled())
                .valueJson(entity.getValueJson())
                .updatedAt(entity.getUpdatedAt())
                .build();
    }
}
