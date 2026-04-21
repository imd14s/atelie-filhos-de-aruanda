package com.atelie.ecommerce.infrastructure.persistence.affiliate.repository;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import com.atelie.ecommerce.infrastructure.persistence.affiliate.entity.AffiliateCouponEntity;

@Repository
public interface JpaAffiliateCouponRepository extends JpaRepository<AffiliateCouponEntity, UUID> {

    Optional<AffiliateCouponEntity> findByAffiliateId(UUID affiliateId);

    Optional<AffiliateCouponEntity> findByCouponId(UUID couponId);

    boolean existsByAffiliateId(UUID affiliateId);

    void deleteByAffiliateId(UUID affiliateId);
}
