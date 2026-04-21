package com.atelie.ecommerce.application.service.subscription;

import com.atelie.ecommerce.infrastructure.persistence.subscription.entity.SubscriptionCouponEntity;
import com.atelie.ecommerce.infrastructure.persistence.subscription.entity.SubscriptionEntity;
import com.atelie.ecommerce.infrastructure.persistence.subscription.repository.JpaSubscriptionCouponRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class SubscriptionCouponService {

    private final JpaSubscriptionCouponRepository couponRepository;
    private static final SecureRandom RANDOM = new SecureRandom();
    private static final String CHARS = "ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789";

    @Transactional
    public List<SubscriptionCouponEntity> generateCouponsForSubscription(SubscriptionEntity subscription) {
        var plan = subscription.getPlan();
        
        Integer couponCount = plan.getCouponBundleCount();
        BigDecimal discountPercentage = plan.getCouponDiscountPercentage();
        Integer validityDays = plan.getCouponValidityDays();
        
        if (couponCount == null || couponCount <= 0) {
            return List.of();
        }
        
        if (discountPercentage == null) {
            discountPercentage = BigDecimal.ZERO;
        }
        
        if (validityDays == null || validityDays <= 0) {
            validityDays = 30;
        }
        
        List<SubscriptionCouponEntity> coupons = new java.util.ArrayList<>();
        
        for (int index = 0; index < couponCount; index++) {
            SubscriptionCouponEntity coupon = SubscriptionCouponEntity.builder()
                    .subscription(subscription)
                    .code(generateCouponCode())
                    .discountPercentage(discountPercentage)
                    .validityDays(validityDays)
                    .maxUsageCount(1)
                    .active(true)
                    .build();
            
            coupons.add(coupon);
        }
        
        return couponRepository.saveAll(coupons);
    }

    public List<SubscriptionCouponEntity> getCouponsBySubscription(UUID subscriptionId) {
        return couponRepository.findBySubscriptionIdAndActiveTrue(subscriptionId);
    }

    public List<SubscriptionCouponEntity> getAllCouponsBySubscription(UUID subscriptionId) {
        return couponRepository.findBySubscriptionId(subscriptionId);
    }

    @Transactional
    public CouponValidationResult validateCoupon(String code, UUID subscriptionId) {
        var couponOpt = couponRepository.findByCodeAndSubscriptionId(code, subscriptionId);
        
        if (couponOpt.isEmpty()) {
            return new CouponValidationResult(false, "Cupom não encontrado nesta assinatura", null, null);
        }
        
        var coupon = couponOpt.get();
        
        if (!coupon.isValid()) {
            if (!coupon.getActive()) {
                return new CouponValidationResult(false, "Cupom está inativo", null, null);
            }
            if (coupon.getMaxUsageCount() != null && coupon.getUsageCount() >= coupon.getMaxUsageCount()) {
                return new CouponValidationResult(false, "Cupom já foi utilizado", null, null);
            }
            if (coupon.getExpiresAt() != null && LocalDateTime.now().isAfter(coupon.getExpiresAt())) {
                return new CouponValidationResult(false, "Cupom expirado em " + coupon.getExpiresAt().toLocalDate(), null, null);
            }
            return new CouponValidationResult(false, "Cupom inválido", null, null);
        }
        
        return new CouponValidationResult(
                true,
                "Cupom válido",
                coupon.getDiscountPercentage(),
                coupon.getDiscountFixed()
        );
    }

    @Transactional
    public boolean useCoupon(String code, UUID subscriptionId) {
        var couponOpt = couponRepository.findByCodeAndSubscriptionId(code, subscriptionId);
        
        if (couponOpt.isEmpty()) {
            return false;
        }
        
        var coupon = couponOpt.get();
        
        if (!coupon.isValid()) {
            return false;
        }
        
        coupon.markAsUsed();
        couponRepository.save(coupon);
        
        return true;
    }

    public record CouponValidationResult(
            boolean valid,
            String message,
            BigDecimal discountPercentage,
            BigDecimal discountFixed
    ) {}

    private String generateCouponCode() {
        StringBuilder codeBuilder = new StringBuilder("AFDA-");
        for (int index = 0; index < 8; index++) {
            codeBuilder.append(CHARS.charAt(RANDOM.nextInt(CHARS.length())));
        }
        return codeBuilder.toString();
    }
}