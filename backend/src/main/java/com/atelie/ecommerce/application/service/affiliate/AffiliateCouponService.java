package com.atelie.ecommerce.application.service.affiliate;


import java.math.BigDecimal;
import java.util.UUID;
import com.atelie.ecommerce.domain.affiliate.model.AffiliateCoupon;
@Service
public interface AffiliateCouponService {
    AffiliateCoupon findById(UUID couponId);
    AffiliateCoupon findByAffiliateId(UUID affiliateId);
    AffiliateCoupon generateCouponForAffiliate(UUID affiliateId, BigDecimal discountPercentage);
    AffiliateCoupon updateDiscountPercentage(UUID affiliateId, BigDecimal newPercentage);
}
