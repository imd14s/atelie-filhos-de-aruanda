package com.atelie.ecommerce.application.service.affiliate;

import java.util.UUID;

import com.atelie.ecommerce.application.dto.affiliate.AffiliateCreateRequest;
import com.atelie.ecommerce.application.dto.affiliate.AffiliateUpdateRequest;
import com.atelie.ecommerce.domain.affiliate.model.Affiliate;
import com.atelie.ecommerce.domain.affiliate.model.AffiliateStatus;

/**
 * Interface para o serviço de Affiliate. Define os contratos para operações de
 * criadores.
 */
public interface AffiliateService {
	Affiliate findById(UUID affiliateId);

	Affiliate findByUserId(UUID userId);

	String getDocumentByUserId(UUID userId);

	String getCellphoneByUserId(UUID userId);

	Affiliate create(Affiliate affiliate);

	Affiliate createFullAffiliate(AffiliateCreateRequest request);

	Affiliate update(UUID affiliateId, AffiliateUpdateRequest request);

	Affiliate approve(UUID affiliateId, java.math.BigDecimal commissionRate);

	Affiliate reject(UUID affiliateId, String reason);

	Affiliate suspend(UUID affiliateId, String reason);

	Affiliate reinstate(UUID affiliateId);

	org.springframework.data.domain.Page<Affiliate> findAll(String status,
			org.springframework.data.domain.Pageable pageable);

	void updateCommissionRate(UUID affiliateId, java.math.BigDecimal rate);

	void validateAccess(AffiliateStatus status, String operation);

	boolean hasAffiliateByUserId(UUID userId);

	Affiliate findByCode(String code);
}
