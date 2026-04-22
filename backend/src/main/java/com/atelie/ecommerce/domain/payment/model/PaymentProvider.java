package com.atelie.ecommerce.domain.payment.model;

import java.time.LocalDateTime;
import java.util.UUID;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PaymentProvider {
	private UUID providerId;

	public UUID getId() {
		return providerId;
	}

	public void setId(UUID id) {
		this.providerId = id;
	}
	private String name;
	private boolean enabled;
	private InstallmentConfig installments;
	private LocalDateTime createdAt;
	private LocalDateTime updatedAt;
}
