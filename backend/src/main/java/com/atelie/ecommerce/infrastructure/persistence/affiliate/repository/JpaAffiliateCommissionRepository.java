package com.atelie.ecommerce.infrastructure.persistence.affiliate.repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import com.atelie.ecommerce.infrastructure.persistence.affiliate.entity.AffiliateCommissionEntity;

@Repository
public interface JpaAffiliateCommissionRepository extends JpaRepository<AffiliateCommissionEntity, UUID> {

    List<AffiliateCommissionEntity> findByAffiliateId(UUID affiliateId);

    List<AffiliateCommissionEntity> findByOrderId(UUID orderId);

    List<AffiliateCommissionEntity> findByAffiliateIdAndStatus(UUID affiliateId, String status);

    List<AffiliateCommissionEntity> findByAvailableAtBefore(LocalDateTime availableAt);

    long countByAffiliateId(UUID affiliateId);
}
