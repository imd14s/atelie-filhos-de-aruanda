package com.atelie.ecommerce.api.marketing.mapper;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;

import com.atelie.ecommerce.application.dto.marketing.ProductViewHistoryResponse;
import com.atelie.ecommerce.infrastructure.persistence.marketing.entity.ProductViewHistoryEntity;




@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.IGNORE)
public interface ProductViewHistoryMapper {

    @Mapping(target = "userId", source = "user.id")
    @Mapping(target = "productId", source = "product.id")
    @Mapping(target = "product", ignore = true) // Needs to be populated by the controller with ProductResponseMapper
    ProductViewHistoryResponse toResponse(ProductViewHistoryEntity entity);
}
