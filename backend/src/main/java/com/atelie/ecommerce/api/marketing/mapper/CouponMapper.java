package com.atelie.ecommerce.api.marketing.mapper;

import java.math.BigDecimal;

import com.atelie.ecommerce.application.dto.marketing.CouponRequestDTO;
import com.atelie.ecommerce.application.dto.marketing.CouponResponseDTO;
import com.atelie.ecommerce.application.dto.marketing.CouponValidationResponse;
import com.atelie.ecommerce.domain.marketing.model.Coupon;
import com.atelie.ecommerce.domain.marketing.model.vo.CouponValidationResult;
import org.springframework.stereotype.Component;





@Component
public class CouponMapper {

    public Coupon toEntity(CouponRequestDTO request) {
        if (request == null) return null;
        return Coupon.builder()
                .code(request.getCode())
                .type(request.getType())
                .value(request.getValue())
                .minPurchaseValue(request.getMinPurchaseValue())
                .usageLimit(request.getMaxUsage())
                .usageLimitPerUser(request.getUsageLimitPerUser())
                .endDate(request.getExpiresAt())
                .active(request.isActive())
                .isPublic(request.getIsPublic())
                .requiresSubscription(request.getRequiresSubscription())
                .validProductIds(request.getValidProductIds())
                .build();
    }

    public CouponResponseDTO toResponse(Coupon coupon) {
        if (coupon == null) return null;
        return new CouponResponseDTO(
            coupon.getId(),
            coupon.getCode(),
            null,
            coupon.getType() != null ? coupon.getType().name() : "FIXED",
            coupon.getValue(),
            coupon.getMinPurchaseValue(),
            coupon.getStartDate(),
            coupon.getEndDate(),
            Boolean.TRUE.equals(coupon.getActive()),
            coupon.getUsageLimit(),
            coupon.getUsedCount() != null ? coupon.getUsedCount() : 0,
            coupon.getUsageLimitPerUser(),
            coupon.getIsPublic(),
            coupon.getRequiresSubscription()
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