package com.atelie.ecommerce.application.dto.affiliate;

import java.math.BigDecimal;



/**
 * DTO para atualização de informações de um criador existente.
 */
public record AffiliateUpdateRequest(
    String name,
    String email,
    String document,
    String code,
    BigDecimal commissionRate,
    String bankCode,
    String bankAgency,
    String bankAccount,
    String bankAccountType,
    String pixKey,
    String status
) {}
