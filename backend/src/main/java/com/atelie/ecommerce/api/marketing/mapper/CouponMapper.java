package com.atelie.ecommerce.api.marketing.mapper;

import com.atelie.ecommerce.api.marketing.dto.CouponResponseDTO;
import com.atelie.ecommerce.api.marketing.dto.CouponValidationResponse;
import com.atelie.ecommerce.domain.marketing.model.Coupon;
import com.atelie.ecommerce.domain.marketing.model.vo.CouponValidationResult;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

@Component
public class CouponMapper {

    public CouponResponseDTO toResponse(Coupon coupon) {
        if (coupon == null) return null;
        return new CouponResponseDTO(
            coupon.getId(),
            coupon.getCode(),
            "", // Descrição se houver campo correspondente no futuro
            coupon.getType() != null ? coupon.getType().name() : "FIXED",
            coupon.getValue(),
            coupon.getMinPurchaseValue(),
            coupon.getEndDate(),
            coupon.getActive() != null ? coupon.getActive() : false,
            coupon.getUsageLimit(),
            coupon.getUsedCount()
        );
    }

    public CouponValidationResponse toValidationResponse(CouponValidationResult result, BigDecimal finalTotal) {
        return new CouponValidationResponse(
            result.valid(),
            result.message(),
            result.coupon() != null ? toResponse(result.coupon()) : null,
            result.discountAmount(),
            finalTotal
        );
    }
}
