package com.atelie.ecommerce.infrastructure.persistence.marketing.mapper;

import com.atelie.ecommerce.domain.marketing.model.Coupon;
import com.atelie.ecommerce.infrastructure.persistence.marketing.entity.CouponEntity;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface CouponPersistenceMapper {
    Coupon toDomain(CouponEntity entity);
    CouponEntity toEntity(Coupon domain);
}
