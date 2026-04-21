package com.atelie.ecommerce.infrastructure.persistence.config;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import com.atelie.ecommerce.domain.config.gateway.AiConfigGateway;
import com.atelie.ecommerce.domain.config.model.AiConfig;
import com.atelie.ecommerce.infrastructure.persistence.config.mapper.AiConfigPersistenceMapper;

@Component
@RequiredArgsConstructor
public class AiConfigGatewayImpl implements AiConfigGateway {

    private final JpaAiConfigRepository repository;
    private final AiConfigPersistenceMapper mapper;

    @Override
    public List<AiConfig> findAll() {
        return repository.findAll().stream()
                .map(mapper::toDomain)
                .collect(Collectors.toList());
    }

    @Override
    public Optional<AiConfig> findByNomeIa(String nomeIa) {
        return repository.findByNomeIaIgnoreCase(nomeIa)
                .map(mapper::toDomain);
    }

    @Override
    public AiConfig save(AiConfig config) {
        AiConfigEntity entity = mapper.toEntity(config);
        AiConfigEntity saved = repository.save(entity);
        return mapper.toDomain(saved);
    }
}
