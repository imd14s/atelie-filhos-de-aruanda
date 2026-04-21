package com.atelie.ecommerce.application.dto.affiliate;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;



/**
 * DTO para dados de comissão do affiliate.
 * Utilizado para retornar informações sobre comissões geradas.
 */
public record AffiliateCommissionDTO(
    UUID id,
    UUID affiliateId,
    UUID orderId,
    BigDecimal value,
    String status,
    LocalDateTime createdAt,
    LocalDateTime availableAt,
    LocalDateTime paidAt
) {}
