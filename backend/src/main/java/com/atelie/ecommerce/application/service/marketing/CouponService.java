package com.atelie.ecommerce.application.service.marketing;

import com.atelie.ecommerce.domain.marketing.model.Coupon;
import com.atelie.ecommerce.infrastructure.persistence.marketing.JpaCouponRepository;
import com.atelie.ecommerce.infrastructure.persistence.marketing.entity.CouponEntity;
import com.atelie.ecommerce.infrastructure.persistence.product.JpaProductVariantRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class CouponService {

    private final JpaCouponRepository couponRepository;
    private final JpaProductVariantRepository variantRepository;

    @Transactional(readOnly = true)
    public List<Coupon> getAll() {
        return couponRepository.findAll(org.springframework.data.domain.Sort.by(org.springframework.data.domain.Sort.Direction.DESC, "createdAt"))
                .stream()
                .map(this::toDomain)
                .collect(Collectors.toList());
    }

    @Transactional
    public Coupon create(Coupon coupon) {
        if (couponRepository.findDistinctByCode(coupon.getCode()).isPresent()) {
            throw new IllegalArgumentException("Código de cupom já existe.");
        }
        CouponEntity entity = toEntity(coupon);
        return toDomain(couponRepository.save(entity));
    }

    @Transactional(readOnly = true)
    public Optional<Coupon> findById(UUID id) {
        return couponRepository.findById(id).map(this::toDomain);
    }

    @Transactional(readOnly = true)
    public Optional<Coupon> findByCode(String code) {
        return couponRepository.findDistinctByCode(code).map(this::toDomain);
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
            return toDomain(couponRepository.save(existing));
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
        return couponRepository.findDistinctByOwnerIdOrOwnerIdIsNullAndActiveTrue(userId)
                .stream()
                .map(this::toDomain)
                .collect(Collectors.toList());
    }

    public Map<String, Object> validate(String code, UUID userId, BigDecimal cartTotal, List<String> cartProductIds) {
        CouponEntity coupon = couponRepository.findDistinctByCode(code)
                .orElseThrow(() -> new NoSuchElementException("Cupom não encontrado."));

        // 1. Expiry
        if (coupon.getEndDate() != null && coupon.getEndDate().isBefore(LocalDateTime.now())) {
            return Map.of("valid", false, "message", "Este cupom expirou.");
        }

        // 2. Total Usage Limit
        if (coupon.getUsageLimit() != null && coupon.getUsedCount() >= coupon.getUsageLimit()) {
            return Map.of("valid", false, "message", "Este cupom atingiu o limite de uso.");
        }

        // 3. Min Purchase
        if (coupon.getMinPurchaseValue() != null && cartTotal.compareTo(coupon.getMinPurchaseValue()) < 0) {
            return Map.of("valid", false, "message", "Valor mínimo para este cupom: R$ " + coupon.getMinPurchaseValue());
        }

        // 4. Ownership
        if (coupon.getOwnerId() != null && !userId.equals(coupon.getOwnerId())) {
            return Map.of("valid", false, "message", "Este cupom não está disponível para você.");
        }

        // 5. Product Restrictions
        List<UUID> validIds = coupon.getValidProductIds();
        if (validIds != null && !validIds.isEmpty()) {
            if (cartProductIds == null || cartProductIds.isEmpty()) {
                return Map.of("valid", false, "message", "Este cupom é válido apenas para produtos específicos.");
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
                return Map.of("valid", false, "message", "Este cupom não é válido para os produtos no seu carrinho.");
            }
        }

        return Map.of("valid", true, "coupon", toDomain(coupon));
    }

    @Transactional
    public void incrementUsage(String code) {
        couponRepository.findDistinctByCode(code).ifPresent(coupon -> {
            coupon.setUsedCount((coupon.getUsedCount() != null ? coupon.getUsedCount() : 0) + 1);
            couponRepository.save(coupon);
        });
    }

    @Transactional
    public void decrementUsage(String code) {
        couponRepository.findDistinctByCode(code).ifPresent(coupon -> {
            if (coupon.getUsedCount() != null && coupon.getUsedCount() > 0) {
                coupon.setUsedCount(coupon.getUsedCount() - 1);
                couponRepository.save(coupon);
            }
        });
    }

    @Transactional
    public Coupon createCoupon(Coupon coupon) {
        CouponEntity entity = CouponEntity.builder()
                .id(coupon.getId() != null ? coupon.getId() : UUID.randomUUID())
                .code(coupon.getCode())
                .type(coupon.getType())
                .value(coupon.getValue())
                .startDate(coupon.getStartDate())
                .endDate(coupon.getEndDate())
                .usageLimit(coupon.getUsageLimit())
                .usedCount(coupon.getUsedCount() != null ? coupon.getUsedCount() : 0)
                .usageLimitPerUser(coupon.getUsageLimitPerUser())
                .minPurchaseValue(coupon.getMinPurchaseValue())
                .ownerId(coupon.getOwnerId())
                .validProductIds(coupon.getValidProductIds())
                .active(coupon.getActive() != null ? coupon.getActive() : true)
                .build();
        
        return toDomain(couponRepository.save(entity));
    }

    private Coupon toDomain(CouponEntity entity) {
        return Coupon.builder()
                .id(entity.getId())
                .code(entity.getCode())
                .type(entity.getType())
                .value(entity.getValue())
                .startDate(entity.getStartDate())
                .endDate(entity.getEndDate())
                .usageLimit(entity.getUsageLimit())
                .usageLimitPerUser(entity.getUsageLimitPerUser())
                .minPurchaseValue(entity.getMinPurchaseValue())
                .ownerId(entity.getOwnerId())
                .usedCount(entity.getUsedCount())
                .active(entity.getActive())
                .createdAt(entity.getCreatedAt())
                .updatedAt(entity.getUpdatedAt())
                .validProductIds(new ArrayList<>(entity.getValidProductIds()))
                .build();
    }

    private CouponEntity toEntity(Coupon domain) {
        return CouponEntity.builder()
                .id(domain.getId())
                .code(domain.getCode())
                .type(domain.getType())
                .value(domain.getValue())
                .startDate(domain.getStartDate())
                .endDate(domain.getEndDate())
                .usageLimit(domain.getUsageLimit())
                .usageLimitPerUser(domain.getUsageLimitPerUser())
                .minPurchaseValue(domain.getMinPurchaseValue())
                .ownerId(domain.getOwnerId())
                .usedCount(domain.getUsedCount())
                .active(domain.getActive())
                .createdAt(domain.getCreatedAt())
                .updatedAt(domain.getUpdatedAt())
                .validProductIds(new ArrayList<>(domain.getValidProductIds()))
                .build();
    }
}
