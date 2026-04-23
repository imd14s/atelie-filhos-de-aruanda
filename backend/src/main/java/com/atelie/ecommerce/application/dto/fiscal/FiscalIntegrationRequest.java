package com.atelie.ecommerce.application.dto.fiscal;

import java.util.UUID;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import org.hibernate.validator.constraints.URL;

public record FiscalIntegrationRequest(UUID id, @NotBlank(message = "Provider name is required") String providerName,
		@NotBlank(message = "API Key is required") String apiKey,
		@NotBlank(message = "API URL is required") @URL(message = "Invalid API URL") String apiUrl,
		@NotNull(message = "Active status is required") Boolean active) {
}
