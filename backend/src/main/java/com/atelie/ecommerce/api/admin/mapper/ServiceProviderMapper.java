package com.atelie.ecommerce.api.admin.mapper;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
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

	// Domínio expõe o id como `providerId`; o DTO renomeou para `identifier`
	// (serializado como "id" via @JsonProperty). Sem este mapping explícito,
	// MapStruct deixava o campo null silenciosamente — quebrando o toggle do
	// admin com PATCH /admin/providers/null para qualquer provedor.
	@Mapping(source = "providerId", target = "identifier")
	ServiceProviderResponse toResponse(ServiceProvider domain);
}
