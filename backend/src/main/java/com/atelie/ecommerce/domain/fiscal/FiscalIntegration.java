package com.atelie.ecommerce.domain.fiscal;

import java.time.Instant;
import java.util.UUID;

/**
 * Modelo de domínio para integração fiscal.
 */
public record FiscalIntegration(
    UUID id,
    String providerName,
    String apiUrl,
    boolean active,
    Instant createdAt,
    Instant updatedAt
) {}
