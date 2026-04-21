package com.atelie.ecommerce.api.fiscal.mapper;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.Named;

import com.atelie.ecommerce.application.dto.fiscal.FiscalIntegrationRequest;
import com.atelie.ecommerce.application.dto.fiscal.FiscalIntegrationResponse;
import com.atelie.ecommerce.domain.fiscal.FiscalIntegration;





@Mapper(componentModel = "spring")
public interface FiscalMapper {

    @Mapping(target = "createdAt", source = "createdAt", qualifiedByName = "toLocalDateTime")
    @Mapping(target = "updatedAt", source = "updatedAt", qualifiedByName = "toLocalDateTime")
    FiscalIntegrationResponse toResponse(FiscalIntegration domain);

    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    FiscalIntegration toDomain(FiscalIntegrationRequest request);

    @Named("toLocalDateTime")
    default LocalDateTime toLocalDateTime(Instant instant) {
        if (instant == null) return null;
        return LocalDateTime.ofInstant(instant, ZoneId.systemDefault());
    }
}
