package com.atelie.ecommerce.infrastructure.persistence.marketing.mapper;

import com.atelie.ecommerce.domain.marketing.model.AbandonedCartConfig;
import com.atelie.ecommerce.infrastructure.persistence.marketing.entity.AbandonedCartConfigEntity;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface AbandonedCartPersistenceMapper {
    AbandonedCartConfig toDomain(AbandonedCartConfigEntity entity);
    AbandonedCartConfigEntity toEntity(AbandonedCartConfig domain);
}
