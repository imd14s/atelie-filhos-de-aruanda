package com.atelie.ecommerce.application.dto.creator;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

/**
 * DTO para resposta completa de dados do Creator.
 * Utilizado para retornar informações completas sobre um creator.
 */
public record CreatorDTO(
    UUID id,
    UUID userId,
    String name,
    String email,
    String code,
    BigDecimal commissionRate,
    String status,
    LocalDateTime createdAt,
    LocalDateTime updatedAt,
    LocalDateTime approvedAt,
    LocalDateTime suspendedAt
) {}
