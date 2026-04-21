package com.atelie.ecommerce.api.marketing.mapper;
import com.atelie.ecommerce.application.dto.marketing.FavoriteResponseDTO;
import com.atelie.ecommerce.domain.marketing.model.ProductFavorite;
import com.atelie.ecommerce.infrastructure.persistence.marketing.entity.ProductFavoriteEntity;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;




@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.IGNORE)
public interface ProductFavoriteMapper {

    @Mapping(target = "userId", source = "user.id")
    @Mapping(target = "productId", source = "product.id")
    @Mapping(target = "productName", source = "product.name")
    @Mapping(target = "productImage", source = "product.firstImageUrl")
    @Mapping(target = "productPrice", source = "product.price")
    @Mapping(target = "product", ignore = true) // Needs to be populated by the controller with ProductResponseMapper
    FavoriteResponseDTO toResponseDTO(ProductFavoriteEntity entity);

    FavoriteResponseDTO toResponseDTO(ProductFavorite domain);
}
