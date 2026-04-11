package com.atelie.ecommerce.application.service.creator;

import com.atelie.ecommerce.domain.creator.model.CreatorCommission;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

/**
 * Interface para o serviço de comissão de Creator.
 * Define os contratos para operações de comissões.
 */
public interface CreatorCommissionService {
    CreatorCommission findById(UUID id);
    List<CreatorCommission> findByCreatorId(UUID creatorId);
    CreatorCommission calculateCommission(UUID creatorId, UUID orderId, BigDecimal orderSubtotal, BigDecimal commissionRate);
    CreatorCommission recordCommission(UUID creatorId, UUID orderId, BigDecimal value);
    void releaseCommissions(UUID creatorId);
    BigDecimal getCommissionSummary(UUID creatorId);
}
