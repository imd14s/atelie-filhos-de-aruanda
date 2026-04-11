package com.atelie.ecommerce.infrastructure.persistence.creator.repository;

import com.atelie.ecommerce.domain.creator.model.CreatorCoupon;
import com.atelie.ecommerce.domain.creator.repository.CreatorCouponRepository;
import com.atelie.ecommerce.infrastructure.persistence.creator.entity.CreatorCouponEntity;
import com.atelie.ecommerce.infrastructure.persistence.creator.mapper.CreatorPersistenceMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Optional;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class CreatorCouponRepositoryImpl implements CreatorCouponRepository {

    private final JpaCreatorCouponRepository jpaRepository;
    private final CreatorPersistenceMapper mapper;

    @Override
    public Optional<CreatorCoupon> findById(UUID id) {
        return jpaRepository.findById(id).map(mapper::toDomain);
    }

    @Override
    public Optional<CreatorCoupon> findByCreatorId(UUID creatorId) {
        return jpaRepository.findByCreatorId(creatorId).map(mapper::toDomain);
    }

    @Override
    public Optional<CreatorCoupon> findByCouponId(UUID couponId) {
        return jpaRepository.findByCouponId(couponId).map(mapper::toDomain);
    }

    @Override
    public CreatorCoupon save(CreatorCoupon coupon) {
        CreatorCouponEntity entity = mapper.toEntity(coupon);
        return mapper.toDomain(jpaRepository.save(entity));
    }

    @Override
    public boolean existsByCreatorId(UUID creatorId) {
        return jpaRepository.existsByCreatorId(creatorId);
    }

    @Override
    public void deleteByCreatorId(UUID creatorId) {
        jpaRepository.deleteByCreatorId(creatorId);
    }
}
