package com.atelie.ecommerce.application.service.marketing;

import com.atelie.ecommerce.domain.marketing.model.AbandonedCartConfig;
import com.atelie.ecommerce.infrastructure.persistence.marketing.JpaAbandonedCartConfigRepository;
import com.atelie.ecommerce.infrastructure.persistence.marketing.entity.AbandonedCartConfigEntity;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AbandonedCartService {

    private final JpaAbandonedCartConfigRepository repository;

    @Transactional(readOnly = true)
    public AbandonedCartConfig getConfig() {
        List<AbandonedCartConfigEntity> configs = repository.findAll();
        if (configs.isEmpty()) {
            return AbandonedCartConfig.builder()
                    .enabled(false)
                    .triggers(new ArrayList<>())
                    .build();
        }
        return toDomain(configs.get(0));
    }

    @Transactional
    public AbandonedCartConfig updateConfig(AbandonedCartConfig domain) {
        repository.deleteAll(); // Singleton approach maintained as per original controller
        AbandonedCartConfigEntity entity = toEntity(domain);
        return toDomain(repository.save(entity));
    }

    private AbandonedCartConfig toDomain(AbandonedCartConfigEntity entity) {
        return AbandonedCartConfig.builder()
                .id(entity.getId())
                .enabled(entity.getEnabled())
                .triggers(entity.getTriggers() != null ? new ArrayList<>(entity.getTriggers()) : new ArrayList<>())
                .metadata(entity.getMetadata())
                .updatedAt(entity.getUpdatedAt())
                .build();
    }

    private AbandonedCartConfigEntity toEntity(AbandonedCartConfig domain) {
        return AbandonedCartConfigEntity.builder()
                .id(domain.getId())
                .enabled(domain.getEnabled())
                .triggers(domain.getTriggers() != null ? new ArrayList<>(domain.getTriggers()) : new ArrayList<>())
                .metadata(domain.getMetadata())
                .updatedAt(domain.getUpdatedAt())
                .build();
    }
}
