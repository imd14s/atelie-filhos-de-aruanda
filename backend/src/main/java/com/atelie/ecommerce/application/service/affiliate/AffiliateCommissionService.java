package com.atelie.ecommerce.application.service.affiliate;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import com.atelie.ecommerce.domain.affiliate.model.AffiliateCommission;

/**
 * Interface para o serviço de comissão de Affiliate. Define os contratos para
 * operações de comissões.
 */
public interface AffiliateCommissionService {
	AffiliateCommission findById(UUID commissionId);

	List<AffiliateCommission> findByAffiliateId(UUID affiliateId);

	AffiliateCommission calculateCommission(UUID affiliateId, UUID orderId, BigDecimal orderSubtotal,
			BigDecimal commissionRate);

	AffiliateCommission recordCommission(UUID affiliateId, UUID orderId, BigDecimal value);

	void releaseCommissions(UUID affiliateId);
	
    void cancelCommission(UUID commissionId, String reason);

    /**
     * Pays a single commission, transitioning it from AVAILABLE to PAID.
     * @param commissionId The UUID of the commission to pay
     * @return The updated commission with status PAID
     * @throws com.atelie.ecommerce.domain.exception.NotFoundException if commission not found
     * @throws IllegalStateException if commission is not in AVAILABLE status
     */
    AffiliateCommission payCommission(UUID commissionId);

    BigDecimal getCommissionSummary(UUID affiliateId);
}
