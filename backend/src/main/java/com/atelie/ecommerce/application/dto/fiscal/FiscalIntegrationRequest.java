package com.atelie.ecommerce.application.dto.fiscal;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.util.UUID;

public record FiscalIntegrationRequest(
        UUID id,
        @NotNull(message = "Provider name is required") String providerName,
        @NotNull(message = "API Key is required") String apiKey,
        @NotNull(message = "API URL is required") String apiUrl,
        @NotNull(message = "Active status is required") Boolean active
) {
}
