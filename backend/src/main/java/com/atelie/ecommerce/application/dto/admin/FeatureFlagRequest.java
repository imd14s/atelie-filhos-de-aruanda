package com.atelie.ecommerce.application.dto.admin;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import jakarta.validation.constraints.NotBlank;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class FeatureFlagRequest {
	@NotBlank(message = "A chave da flag é obrigatória")
	private String flagKey;

	private boolean enabled;
	private String valueJson;
}
