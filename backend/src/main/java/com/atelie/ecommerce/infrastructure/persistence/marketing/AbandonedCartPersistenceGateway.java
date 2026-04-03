package com.atelie.ecommerce.infrastructure.persistence.marketing;

import com.atelie.ecommerce.domain.marketing.gateway.AbandonedCartGateway;
import com.atelie.ecommerce.domain.marketing.model.AbandonedCartConfig;
import com.atelie.ecommerce.infrastructure.persistence.marketing.entity.AbandonedCartConfigEntity;
import com.atelie.ecommerce.infrastructure.persistence.marketing.mapper.AbandonedCartPersistenceMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Optional;

@Component
@RequiredArgsConstructor
public class AbandonedCartPersistenceGateway implements AbandonedCartGateway {

    private final JpaAbandonedCartConfigRepository repository;
    private final AbandonedCartPersistenceMapper mapper;

    @Override
    public Optional<AbandonedCartConfig> findFirst() {
        return repository.findAll().stream().findFirst().map(mapper::toDomain);
    }

    @Override
    public AbandonedCartConfig save(AbandonedCartConfig config) {
        AbandonedCartConfigEntity entity = mapper.toEntity(config);
        return mapper.toDomain(repository.save(entity));
    }

    @Override
    public void deleteAll() {
        repository.deleteAll();
    }
}
