package com.atelie.ecommerce.application.dto.affiliate;

import java.util.List;



/**
 * DTO para extrato completo de comissões, incluindo lista e resumo.
 */
public record AffiliateCommissionStatementDTO(
    List<AffiliateCommissionDTO> commissions,
    AffiliateCommissionSummaryDTO summary
) {}
