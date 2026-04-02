package com.atelie.ecommerce.api.admin.mapper;

import com.atelie.ecommerce.api.admin.dto.ServiceProviderResponse;
import com.atelie.ecommerce.infrastructure.persistence.service.model.ServiceProviderEntity;
import org.mapstruct.Mapper;
import org.mapstruct.ReportingPolicy;

/**
 * Mapper para conversão entre ServiceProviderEntity e ServiceProviderResponse DTO.
 * Utiliza MapStruct conforme definido no Master Index.
 */
@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.IGNORE)
public interface ServiceProviderMapper {

    ServiceProviderResponse toResponse(ServiceProviderEntity entity);
}
