package com.atelie.ecommerce.domain.service.model;

import java.time.LocalDateTime;
import java.util.UUID;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Modelo de domínio para Provedores de Serviço. Representa a entidade de
 * negócio independente de infraestrutura ou persistência.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ServiceProvider {
 private UUID providerId;
 	private ServiceType serviceType;
 	private String code;
 	private String title;
 	private boolean enabled;
 	private int priority;
 	private String driverKey;
 	private boolean healthEnabled;
 	private LocalDateTime createdAt;
 	private LocalDateTime updatedAt;

 public static ServiceProviderBuilder builder() {
  return new ServiceProviderBuilder();
 }

public static class ServiceProviderBuilder {
 	public ServiceProviderBuilder id(UUID id) {
 		this.providerId = id;
 		return this;
 	}
 }

 public UUID getId() {
  return providerId;
 }

    

}
