package com.atelie.ecommerce.infrastructure.persistence.service.mapper;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import com.atelie.ecommerce.domain.service.model.ServiceProvider;
import com.atelie.ecommerce.infrastructure.persistence.service.model.ServiceProviderEntity;

@Mapper(componentModel = "spring")
public interface ServiceProviderPersistenceMapper {

	// A entidade expoe "id" (getId/setId) e o dominio tambem tem setId, que ja
	// preenche o providerId; "title" e apenas um apelido de "name" (setTitle).
	@Mapping(target = "providerId", ignore = true)
	@Mapping(target = "title", ignore = true)
	ServiceProvider toDomain(ServiceProviderEntity entity);

	ServiceProviderEntity toEntity(ServiceProvider domain);
}
