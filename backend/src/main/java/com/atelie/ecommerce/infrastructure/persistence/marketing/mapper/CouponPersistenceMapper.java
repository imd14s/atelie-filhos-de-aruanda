package com.atelie.ecommerce.infrastructure.persistence.marketing.mapper;


import org.mapstruct.Mapper;
import com.atelie.ecommerce.domain.marketing.model.Coupon;
import com.atelie.ecommerce.infrastructure.persistence.marketing.entity.CouponEntity;
@Mapper(componentModel = "spring")
public interface CouponPersistenceMapper {
    Coupon toDomain(CouponEntity entity);
    CouponEntity toEntity(Coupon domain);
}
