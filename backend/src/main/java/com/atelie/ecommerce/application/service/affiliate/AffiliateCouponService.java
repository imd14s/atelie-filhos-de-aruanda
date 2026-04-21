package com.atelie.ecommerce.application.service.affiliate;

import com.atelie.ecommerce.domain.affiliate.model.AffiliateCoupon;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.UUID;

@Service
public interface AffiliateCouponService {
    AffiliateCoupon findById(UUID couponId);
    AffiliateCoupon findByAffiliateId(UUID affiliateId);
    AffiliateCoupon generateCouponForAffiliate(UUID affiliateId, BigDecimal discountPercentage);
    AffiliateCoupon updateDiscountPercentage(UUID affiliateId, BigDecimal newPercentage);
}
