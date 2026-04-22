package com.atelie.ecommerce.domain.service.model;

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
public class ServiceProviderConfig {
	private UUID id;
	private UUID providerId;
	private String environment;
	private Integer version;
	private boolean active;
	private String providerCode;
	private String configJson;
	private LocalDateTime updatedAt;
}
