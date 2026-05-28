package com.atelie.ecommerce.infrastructure.persistence.affiliate.repository;

import java.util.Optional;
import java.util.UUID;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Component;

import com.atelie.ecommerce.domain.affiliate.model.AffiliateCoupon;
import com.atelie.ecommerce.domain.affiliate.repository.AffiliateCouponRepository;
import com.atelie.ecommerce.infrastructure.persistence.affiliate.mapper.AffiliatePersistenceMapper;

/**
 * Implementation of {@link AffiliateCouponRepository} using JPA.
 * Self-contained — queries only the {@code affiliate_coupons} table.
 */
@Component
@RequiredArgsConstructor
public class AffiliateCouponRepositoryImpl implements AffiliateCouponRepository {

private final JpaAffiliateCouponRepository jpaRepository;
private final AffiliatePersistenceMapper mapper;

@Override
public Optional<AffiliateCoupon> findById(UUID id) {
return jpaRepository.findById(id).map(mapper::toDomain);
}

@Override
public Optional<AffiliateCoupon> findByAffiliateId(UUID affiliateId) {
return jpaRepository.findByAffiliateId(affiliateId).map(mapper::toDomain);
}

@Override
public Optional<AffiliateCoupon> findByCode(String code) {
return jpaRepository.findByCode(code).map(mapper::toDomain);
}

@Override
public AffiliateCoupon save(AffiliateCoupon coupon) {
return mapper.toDomain(jpaRepository.save(mapper.toEntity(coupon)));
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
