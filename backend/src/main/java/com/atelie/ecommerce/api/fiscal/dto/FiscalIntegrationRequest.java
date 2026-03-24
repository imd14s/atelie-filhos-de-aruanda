package com.atelie.ecommerce.api.fiscal.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.util.UUID;

public record FiscalIntegrationRequest(
        UUID id,
        @NotBlank(message = "Provider name is required") String providerName,
        @NotBlank(message = "API Key is required") String apiKey,
        @NotBlank(message = "API URL is required") String apiUrl,
        @NotNull(message = "Active status is required") Boolean active
) {
}
