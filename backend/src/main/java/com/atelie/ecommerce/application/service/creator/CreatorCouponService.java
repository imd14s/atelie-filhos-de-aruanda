package com.atelie.ecommerce.application.service.creator;

import com.atelie.ecommerce.domain.creator.model.CreatorCoupon;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.UUID;

@Service
public interface CreatorCouponService {
    CreatorCoupon findById(UUID id);
    CreatorCoupon findByCreatorId(UUID creatorId);
    CreatorCoupon generateCouponForCreator(UUID creatorId, BigDecimal discountPercentage);
    CreatorCoupon updateDiscountPercentage(UUID creatorId, BigDecimal newPercentage);
}
