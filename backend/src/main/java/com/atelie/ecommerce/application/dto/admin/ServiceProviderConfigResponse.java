package com.atelie.ecommerce.application.dto.admin;

import java.time.LocalDateTime;
import java.util.UUID;

import lombok.Builder;
import lombok.Data;

import com.fasterxml.jackson.annotation.JsonProperty;

@Data
@Builder
public class ServiceProviderConfigResponse {

@JsonProperty("id")
private UUID identifier;
	private UUID providerId;
	private String environment;
	private int version;
	private boolean active;
	private String providerCode;
	private LocalDateTime updatedAt;
	private String configJson;
	private boolean hasConfiguration;
}
