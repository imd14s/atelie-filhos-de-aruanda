package com.atelie.ecommerce.domain.service.model;

import java.time.LocalDateTime;
import java.util.UUID;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class ServiceProviderConfig {
	private UUID configId;

	public UUID getId() {
		return configId;
	}

	public void setId(UUID id) {
		this.configId = id;
	}
	private UUID providerId;
	private String environment;
	private Integer version;
	private boolean active;
	private String providerCode;
	private String configJson;
	private LocalDateTime updatedAt;
}
