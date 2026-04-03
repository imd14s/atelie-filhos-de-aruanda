package com.atelie.ecommerce.infrastructure.persistence.config.mapper;

import com.atelie.ecommerce.domain.config.model.AiConfig;
import com.atelie.ecommerce.infrastructure.persistence.config.AiConfigEntity;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface AiConfigPersistenceMapper {
    AiConfig toDomain(AiConfigEntity entity);
    AiConfigEntity toEntity(AiConfig domain);
}
