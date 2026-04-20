package com.atelie.ecommerce.application.service.affiliate;

import com.atelie.ecommerce.domain.affiliate.model.Affiliate;
import com.atelie.ecommerce.domain.affiliate.model.AffiliateStatus;
import com.atelie.ecommerce.application.dto.affiliate.AffiliateCreateRequest;
import com.atelie.ecommerce.application.dto.affiliate.AffiliateUpdateRequest;

import java.util.UUID;

/**
 * Interface para o serviço de Affiliate.
 * Define os contratos para operações de criadores.
 */
public interface AffiliateService {
Affiliate findById(UUID id);
Affiliate findByUserId(UUID userId);
String getDocumentByUserId(UUID userId);
String getCellphoneByUserId(UUID userId);
Affiliate create(Affiliate affiliate);
Affiliate createFullAffiliate(AffiliateCreateRequest request);
Affiliate update(UUID id, AffiliateUpdateRequest request);
Affiliate approve(UUID id, java.math.BigDecimal commissionRate);
Affiliate reject(UUID id, String reason);
Affiliate suspend(UUID id, String reason);
Affiliate reinstate(UUID id);
org.springframework.data.domain.Page<Affiliate> findAll(String status, org.springframework.data.domain.Pageable pageable);
void updateCommissionRate(UUID id, java.math.BigDecimal rate);

    void validateAccess(AffiliateStatus status, String operation);

    boolean hasAffiliateByUserId(UUID userId);
}
