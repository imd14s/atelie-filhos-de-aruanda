package com.atelie.ecommerce.application.dto.admin;

import java.time.LocalDateTime;
import java.util.UUID;

import lombok.Builder;
import lombok.Data;

import com.atelie.ecommerce.domain.service.model.ServiceType;
import com.fasterxml.jackson.annotation.JsonProperty;

@Data
@Builder
public class ServiceProviderResponse {
@JsonProperty("id")
private UUID identifier;
private ServiceType serviceType;
	private String code;
	private String title;
	private boolean enabled;
	private int priority;
	private String driverKey;
	private boolean healthEnabled;
	private LocalDateTime createdAt;
	private LocalDateTime updatedAt;
}
