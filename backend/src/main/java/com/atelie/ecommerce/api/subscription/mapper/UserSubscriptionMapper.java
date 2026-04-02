package com.atelie.ecommerce.api.subscription.mapper;

import com.atelie.ecommerce.api.subscription.dto.UserSubscriptionResponse;
import com.atelie.ecommerce.api.subscription.dto.UserSubscriptionItemResponse;
import com.atelie.ecommerce.infrastructure.persistence.subscription.entity.SubscriptionEntity;
import com.atelie.ecommerce.infrastructure.persistence.subscription.entity.SubscriptionItemEntity;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.IGNORE)
public interface UserSubscriptionMapper {

    @Mapping(target = "planId", source = "plan.id")
    UserSubscriptionResponse toResponse(SubscriptionEntity entity);

    @Mapping(target = "productId", source = "product.id")
    @Mapping(target = "productVariantId", source = "variant.id")
    @Mapping(target = "productName", source = "product.name")
    UserSubscriptionItemResponse toItemResponse(SubscriptionItemEntity entity);
}
