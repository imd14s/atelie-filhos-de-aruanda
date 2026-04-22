package com.atelie.ecommerce.api.admin.mapper;

import org.mapstruct.Mapper;
import org.mapstruct.ReportingPolicy;

import com.atelie.ecommerce.application.dto.admin.ServiceProviderResponse;
import com.atelie.ecommerce.domain.service.model.ServiceProvider;

/**
 * Mapper para conversão entre ServiceProvider (Domínio) entity
 * ServiceProviderResponse (DTO). Utiliza MapStruct conforme definido no Master
 * Index.
 */
@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.IGNORE)
public interface ServiceProviderMapper {

	ServiceProviderResponse toResponse(ServiceProvider domain);
}
