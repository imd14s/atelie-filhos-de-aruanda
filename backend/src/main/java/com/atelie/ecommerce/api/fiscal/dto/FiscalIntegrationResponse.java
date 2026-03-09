package com.atelie.ecommerce.api.fiscal.dto;

import java.time.LocalDateTime;
import java.util.UUID;

public record FiscalIntegrationResponse(
        UUID id,
        String providerName,
        String apiUrl,
        boolean active,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
}
