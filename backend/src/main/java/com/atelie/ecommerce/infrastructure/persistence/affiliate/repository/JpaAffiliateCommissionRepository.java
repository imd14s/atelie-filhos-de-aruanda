package com.atelie.ecommerce.infrastructure.persistence.affiliate.repository;

import com.atelie.ecommerce.infrastructure.persistence.affiliate.entity.AffiliateCommissionEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Repository
public interface JpaAffiliateCommissionRepository extends JpaRepository<AffiliateCommissionEntity, UUID> {

    List<AffiliateCommissionEntity> findByAffiliateId(UUID affiliateId);

    List<AffiliateCommissionEntity> findByOrderId(UUID orderId);

    List<AffiliateCommissionEntity> findByAffiliateIdAndStatus(UUID affiliateId, String status);

    List<AffiliateCommissionEntity> findByAvailableAtBefore(LocalDateTime availableAt);

    long countByAffiliateId(UUID affiliateId);
}
