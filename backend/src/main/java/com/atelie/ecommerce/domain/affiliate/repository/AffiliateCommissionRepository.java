package com.atelie.ecommerce.domain.affiliate.repository;

import com.atelie.ecommerce.domain.affiliate.model.AffiliateCommission;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface AffiliateCommissionRepository {
    Optional<AffiliateCommission> findById(UUID commissionId);
    List<AffiliateCommission> findByAffiliateId(UUID affiliateId);
    List<AffiliateCommission> findByOrderId(UUID orderId);
    List<AffiliateCommission> findByAffiliateIdAndStatus(UUID affiliateId, com.atelie.ecommerce.domain.affiliate.model.CommissionStatus status);
    List<AffiliateCommission> findByAvailableAtBefore(LocalDateTime availableAt);
    AffiliateCommission save(AffiliateCommission commission);
    long countByAffiliateId(UUID affiliateId);
}
