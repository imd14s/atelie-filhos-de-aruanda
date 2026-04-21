package com.atelie.ecommerce.application.dto.admin;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.util.UUID;



public record ServiceProviderConfigRequest(
        @NotNull(message = "Provider ID is required") UUID providerId,
        @NotBlank(message = "Environment is required") String environment,
        String providerCode,
        @NotBlank(message = "Config JSON is required") String configJson
) {
}
