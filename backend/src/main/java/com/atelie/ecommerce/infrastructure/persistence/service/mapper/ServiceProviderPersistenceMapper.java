package com.atelie.ecommerce.infrastructure.persistence.service.mapper;


import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import com.atelie.ecommerce.domain.service.model.ServiceProvider;
import com.atelie.ecommerce.infrastructure.persistence.service.model.ServiceProviderEntity;
@Mapper(componentModel = "spring")
public interface ServiceProviderPersistenceMapper {

    ServiceProvider toDomain(ServiceProviderEntity entity);

    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    ServiceProviderEntity toEntity(ServiceProvider domain);
}
