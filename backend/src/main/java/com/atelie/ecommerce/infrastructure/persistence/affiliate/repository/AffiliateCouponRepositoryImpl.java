package com.atelie.ecommerce.infrastructure.persistence.affiliate.repository;

import com.atelie.ecommerce.domain.affiliate.model.AffiliateCoupon;
import com.atelie.ecommerce.domain.affiliate.repository.AffiliateCouponRepository;
import com.atelie.ecommerce.infrastructure.persistence.affiliate.entity.AffiliateCouponEntity;
import com.atelie.ecommerce.infrastructure.persistence.affiliate.mapper.AffiliatePersistenceMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Optional;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class AffiliateCouponRepositoryImpl implements AffiliateCouponRepository {

    private final JpaAffiliateCouponRepository jpaRepository;
    private final AffiliatePersistenceMapper mapper;

    @Override
    public Optional<AffiliateCoupon> findById(UUID couponId) {
        return jpaRepository.findById(couponId).map(mapper::toDomain);
    }

    @Override
    public Optional<AffiliateCoupon> findByAffiliateId(UUID affiliateId) {
        return jpaRepository.findByAffiliateId(affiliateId).map(mapper::toDomain);
    }

    @Override
    public Optional<AffiliateCoupon> findByCouponId(UUID couponId) {
        return jpaRepository.findByCouponId(couponId).map(mapper::toDomain);
    }

    @Override
    public AffiliateCoupon save(AffiliateCoupon coupon) {
        AffiliateCouponEntity entity = mapper.toEntity(coupon);
        return mapper.toDomain(jpaRepository.save(entity));
    }

    @Override
    public boolean existsByAffiliateId(UUID affiliateId) {
        return jpaRepository.existsByAffiliateId(affiliateId);
    }

    @Override
    public void deleteByAffiliateId(UUID affiliateId) {
        jpaRepository.deleteByAffiliateId(affiliateId);
    }
}
