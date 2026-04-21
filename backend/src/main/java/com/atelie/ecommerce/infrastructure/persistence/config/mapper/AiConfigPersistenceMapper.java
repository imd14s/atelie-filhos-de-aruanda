package com.atelie.ecommerce.infrastructure.persistence.config.mapper;

import org.mapstruct.Mapper;

import com.atelie.ecommerce.domain.config.model.AiConfig;
import com.atelie.ecommerce.infrastructure.persistence.config.AiConfigEntity;

@Mapper(componentModel = "spring")
public interface AiConfigPersistenceMapper {
    AiConfig toDomain(AiConfigEntity entity);
    AiConfigEntity toEntity(AiConfig domain);
}
