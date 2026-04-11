package com.atelie.ecommerce.application.dto.affiliate;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

/**
 * DTO para resposta completa de dados do Affiliate.
 * Utilizado para retornar informações completas sobre um affiliate.
 */
public record AffiliateDTO(
    UUID id,
    UUID userId,
    String name,
    String email,
    String document,
    String code,
    BigDecimal commissionRate,
    String status,
    String bankCode,
    String bankAgency,
    String bankAccount,
    String bankAccountType,
    String pixKey,
    LocalDateTime appliedAt,
    LocalDateTime approvedAt,
    LocalDateTime rejectedAt,
    LocalDateTime suspendedAt,
    String rejectionReason,
    String suspensionReason,
    LocalDateTime createdAt,
    LocalDateTime updatedAt
) {}
