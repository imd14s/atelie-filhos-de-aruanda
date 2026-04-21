package com.atelie.ecommerce.application.service.affiliate;

import com.atelie.ecommerce.domain.affiliate.model.AffiliateCommission;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

/**
 * Interface para o serviço de comissão de Affiliate.
 * Define os contratos para operações de comissões.
 */
public interface AffiliateCommissionService {
    AffiliateCommission findById(UUID commissionId);
    List<AffiliateCommission> findByAffiliateId(UUID affiliateId);
    AffiliateCommission calculateCommission(UUID affiliateId, UUID orderId, BigDecimal orderSubtotal, BigDecimal commissionRate);
    AffiliateCommission recordCommission(UUID affiliateId, UUID orderId, BigDecimal value);
    void releaseCommissions(UUID affiliateId);
    BigDecimal getCommissionSummary(UUID affiliateId);
}
