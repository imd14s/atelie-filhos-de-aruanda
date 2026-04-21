package com.atelie.ecommerce.application.dto.affiliate;

import java.util.UUID;



/**
 * DTO para solicitação de criação de affiliate.
 * Utilizado quando um customer solicita virar affiliate.
 */
public record AffiliateRequest(
    UUID userId,
    String name,
    String email
) {}
