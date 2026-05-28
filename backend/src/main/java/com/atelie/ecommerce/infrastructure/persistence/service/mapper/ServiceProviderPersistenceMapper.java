package com.atelie.ecommerce.infrastructure.persistence.service.mapper;

import org.mapstruct.Mapper;

import com.atelie.ecommerce.domain.service.model.ServiceProvider;
import com.atelie.ecommerce.infrastructure.persistence.service.model.ServiceProviderEntity;

@Mapper(componentModel = "spring")
public interface ServiceProviderPersistenceMapper {

	ServiceProvider toDomain(ServiceProviderEntity entity);

	ServiceProviderEntity toEntity(ServiceProvider domain);
}
