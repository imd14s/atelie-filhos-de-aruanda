package com.atelie.ecommerce.application.dto.settings;

import java.time.LocalDateTime;
import java.util.UUID;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import com.fasterxml.jackson.annotation.JsonProperty;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PaymentProviderResponse {
@JsonProperty("id")
private UUID identifier;
private String title;
	private boolean enabled;
	private InstallmentConfigResponse installments;
	private LocalDateTime createdAt;
	private LocalDateTime updatedAt;
}
