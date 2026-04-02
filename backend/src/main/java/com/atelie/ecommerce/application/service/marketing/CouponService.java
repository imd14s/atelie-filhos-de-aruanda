package com.atelie.ecommerce.application.service.marketing;

import com.atelie.ecommerce.domain.marketing.model.Coupon;
import com.atelie.ecommerce.domain.marketing.model.vo.CouponValidationResult;
import com.atelie.ecommerce.domain.marketing.repository.CouponRepository;
import com.atelie.ecommerce.infrastructure.persistence.product.JpaProductVariantRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;

@Service
@RequiredArgsConstructor
public class CouponService {

    private final CouponRepository couponRepository;
    private final JpaProductVariantRepository variantRepository;

    @Transactional(readOnly = true)
    public List<Coupon> getAll() {
        return couponRepository.findAll(org.springframework.data.domain.Sort.by(org.springframework.data.domain.Sort.Direction.DESC, "createdAt"));
    }

    @Transactional
    public Coupon create(Coupon coupon) {
        if (couponRepository.findByCode(coupon.getCode()).isPresent()) {
            throw new IllegalArgumentException("Código de cupom já existe.");
        }
        return couponRepository.save(coupon);
    }

    @Transactional(readOnly = true)
    public Optional<Coupon> findById(UUID id) {
        return couponRepository.findById(id);
    }

    @Transactional(readOnly = true)
    public Optional<Coupon> findByCode(String code) {
        return couponRepository.findByCode(code);
    }

    @Transactional
    public Coupon update(UUID id, Coupon details) {
        return couponRepository.findById(id).map(existing -> {
            existing.setCode(details.getCode());
            existing.setType(details.getType());
            existing.setValue(details.getValue());
            existing.setUsageLimit(details.getUsageLimit());
            existing.setUsageLimitPerUser(details.getUsageLimitPerUser());
            existing.setMinPurchaseValue(details.getMinPurchaseValue());
            existing.setStartDate(details.getStartDate());
            existing.setEndDate(details.getEndDate());
            existing.setOwnerId(details.getOwnerId());
            existing.setActive(details.getActive());
            existing.setValidProductIds(details.getValidProductIds());
            return couponRepository.save(existing);
        }).orElseThrow(() -> new NoSuchElementException("Cupom não encontrado."));
    }

    @Transactional
    public void delete(UUID id) {
        if (couponRepository.existsById(id)) {
            couponRepository.deleteById(id);
        } else {
            throw new NoSuchElementException("Cupom não encontrado.");
        }
    }

    @Transactional(readOnly = true)
    public List<Coupon> getMyCoupons(UUID userId) {
        return couponRepository.findMyCoupons(userId);
    }

    public CouponValidationResult validate(String code, UUID userId, BigDecimal cartTotal, List<String> cartProductIds) {
        Coupon coupon = couponRepository.findByCode(code)
                .orElseThrow(() -> new NoSuchElementException("Cupom não encontrado."));

        // 1. Expiry
        if (coupon.getEndDate() != null && coupon.getEndDate().isBefore(LocalDateTime.now())) {
            return CouponValidationResult.invalid("Este cupom expirou.");
        }

        // 2. Total Usage Limit
        if (coupon.getUsageLimit() != null && coupon.getUsedCount() >= coupon.getUsageLimit()) {
            return CouponValidationResult.invalid("Este cupom atingiu o limite de uso.");
        }

        // 3. Min Purchase
        if (coupon.getMinPurchaseValue() != null && cartTotal.compareTo(coupon.getMinPurchaseValue()) < 0) {
            return CouponValidationResult.invalid("Valor mínimo para este cupom: R$ " + coupon.getMinPurchaseValue());
        }

        // 4. Ownership
        if (coupon.getOwnerId() != null && !userId.equals(coupon.getOwnerId())) {
            return CouponValidationResult.invalid("Este cupom não está disponível para você.");
        }

        // 5. Product Restrictions
        List<UUID> validIds = coupon.getValidProductIds();
        if (validIds != null && !validIds.isEmpty()) {
            if (cartProductIds == null || cartProductIds.isEmpty()) {
                return CouponValidationResult.invalid("Este cupom é válido apenas para produtos específicos.");
            }

            Set<UUID> resolvedProductIds = new HashSet<>();
            for (String idStr : cartProductIds) {
                try {
                    UUID rawId = UUID.fromString(idStr);
                    resolvedProductIds.add(rawId);
                    variantRepository.findById(rawId).ifPresent(v -> {
                        if (v.getProduct() != null) {
                            resolvedProductIds.add(v.getProduct().getId());
                        }
                    });
                } catch (Exception ignored) {}
            }

            boolean hasValidProduct = resolvedProductIds.stream().anyMatch(validIds::contains);
            if (!hasValidProduct) {
                return CouponValidationResult.invalid("Este cupom não é válido para os produtos no seu carrinho.");
            }
        }

        BigDecimal discountAmount = calculateDiscount(coupon, cartTotal);
        return CouponValidationResult.valid(coupon, discountAmount);
    }

    private BigDecimal calculateDiscount(Coupon coupon, BigDecimal cartTotal) {
        if (Coupon.CouponType.FIXED.equals(coupon.getType())) {
            return coupon.getValue().min(cartTotal);
        } else if (Coupon.CouponType.PERCENTAGE.equals(coupon.getType())) {
            return cartTotal.multiply(coupon.getValue()).divide(new BigDecimal("100"), 2, java.math.RoundingMode.HALF_UP);
        }
        return BigDecimal.ZERO;
    }

    @Transactional
    public void incrementUsage(String code) {
        couponRepository.findByCode(code).ifPresent(coupon -> {
            coupon.setUsedCount((coupon.getUsedCount() != null ? coupon.getUsedCount() : 0) + 1);
            couponRepository.save(coupon);
        });
    }

    @Transactional
    public void decrementUsage(String code) {
        couponRepository.findByCode(code).ifPresent(coupon -> {
            if (coupon.getUsedCount() != null && coupon.getUsedCount() > 0) {
                coupon.setUsedCount(coupon.getUsedCount() - 1);
                couponRepository.save(coupon);
            }
        });
    }

    @Transactional
    public Coupon createCoupon(Coupon coupon) {
        if (coupon.getUsedCount() == null) {
            coupon.setUsedCount(0);
        }
        if (coupon.getActive() == null) {
            coupon.setActive(true);
        }
        return couponRepository.save(coupon);
    }
}
