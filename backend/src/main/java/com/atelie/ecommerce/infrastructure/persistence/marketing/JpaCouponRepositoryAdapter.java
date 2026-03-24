package com.atelie.ecommerce.infrastructure.persistence.marketing;

import com.atelie.ecommerce.domain.marketing.model.Coupon;
import com.atelie.ecommerce.domain.marketing.repository.CouponRepository;
import com.atelie.ecommerce.infrastructure.persistence.marketing.entity.CouponEntity;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

@Repository
@RequiredArgsConstructor
public class JpaCouponRepositoryAdapter implements CouponRepository {

    private final JpaCouponRepository jpaRepository;

    @Override
    public List<Coupon> findAll() {
        return jpaRepository.findAll().stream().map(this::toDomain).collect(Collectors.toList());
    }

    @Override
    public List<Coupon> findAll(Sort sort) {
        return jpaRepository.findAll(sort).stream().map(this::toDomain).collect(Collectors.toList());
    }

    @Override
    public Optional<Coupon> findById(UUID id) {
        return jpaRepository.findById(id).map(this::toDomain);
    }

    @Override
    public Optional<Coupon> findByCode(String code) {
        return jpaRepository.findDistinctByCode(code).map(this::toDomain);
    }

    @Override
    public List<Coupon> findMyCoupons(UUID userId) {
        return jpaRepository.findDistinctByOwnerIdOrOwnerIdIsNullAndActiveTrue(userId)
                .stream()
                .map(this::toDomain)
                .collect(Collectors.toList());
    }

    @Override
    public Coupon save(Coupon coupon) {
        CouponEntity entity = toEntity(coupon);
        return toDomain(jpaRepository.save(entity));
    }

    @Override
    public void deleteById(UUID id) {
        jpaRepository.deleteById(id);
    }

    @Override
    public boolean existsById(UUID id) {
        return jpaRepository.existsById(id);
    }

    @Override
    public void deleteAll() {
        jpaRepository.deleteAll();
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
                .validProductIds(entity.getValidProductIds() != null ? new ArrayList<>(entity.getValidProductIds()) : new ArrayList<>())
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
                .validProductIds(domain.getValidProductIds() != null ? new ArrayList<>(domain.getValidProductIds()) : new ArrayList<>())
                .build();
    }
}
