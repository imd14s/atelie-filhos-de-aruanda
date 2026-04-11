package com.atelie.ecommerce.infrastructure.persistence.creator.repository;

import com.atelie.ecommerce.infrastructure.persistence.creator.entity.CreatorCouponEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface JpaCreatorCouponRepository extends JpaRepository<CreatorCouponEntity, UUID> {

    Optional<CreatorCouponEntity> findByCreatorId(UUID creatorId);

    Optional<CreatorCouponEntity> findByCouponId(UUID couponId);

    boolean existsByCreatorId(UUID creatorId);

    void deleteByCreatorId(UUID creatorId);
}
