package com.atelie.ecommerce.application.dto.affiliate;

import java.time.LocalDateTime;
import java.util.UUID;



/**
 * DTO para mensagem de suporte do affiliate.
 * Utilizado para comunicação entre affiliate e admin.
 */
public record AffiliateSupportMessageDTO(
    UUID id,
    UUID affiliateId,
    String message,
    String response,
    String status,
    LocalDateTime createdAt,
    LocalDateTime respondedAt
) {}
