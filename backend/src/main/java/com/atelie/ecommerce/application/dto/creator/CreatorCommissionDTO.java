package com.atelie.ecommerce.application.dto.creator;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

/**
 * DTO para dados de comissão do creator.
 * Utilizado para retornar informações sobre comissões geradas.
 */
public record CreatorCommissionDTO(
    UUID id,
    UUID creatorId,
    UUID orderId,
    BigDecimal value,
    String status,
    LocalDateTime createdAt,
    LocalDateTime availableAt,
    LocalDateTime paidAt
) {}
