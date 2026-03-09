package com.atelie.ecommerce.api.admin.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.util.UUID;

public record ServiceProviderConfigRequest(
        @NotNull(message = "Provider ID is required") UUID providerId,
        @NotBlank(message = "Environment is required") String environment,
        @NotBlank(message = "Provider Code is required") String providerCode,
        String secretsRef,
        @NotBlank(message = "Config JSON is required") String configJson
) {
}
