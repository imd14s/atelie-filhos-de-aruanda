package com.atelie.ecommerce.domain.service.model;

import java.time.LocalDateTime;
import java.util.UUID;

public class ServiceProviderConfig {
	private UUID id;
	private UUID providerId;
	private String environment;
	private Integer version;
	private boolean active;
	private String providerCode;
	private String configJson;
	private LocalDateTime updatedAt;

	public ServiceProviderConfig() {
	}

	public ServiceProviderConfig(UUID id, UUID providerId, String environment, Integer version, boolean active,
			String providerCode, String configJson, LocalDateTime updatedAt) {
		this.id = id;
		this.providerId = providerId;
		this.environment = environment;
		this.version = version;
		this.active = active;
		this.providerCode = providerCode;
		this.configJson = configJson;
		this.updatedAt = updatedAt;
	}

	public UUID getId() {
		return id;
	}

	public void setId(UUID id) {
		this.id = id;
	}

	public UUID getProviderId() {
		return providerId;
	}

	public void setProviderId(UUID providerId) {
		this.providerId = providerId;
	}

	public String getEnvironment() {
		return environment;
	}

	public void setEnvironment(String environment) {
		this.environment = environment;
	}

	public Integer getVersion() {
		return version;
	}

	public void setVersion(Integer version) {
		this.version = version;
	}

	public boolean isActive() {
		return active;
	}

	public void setActive(boolean active) {
		this.active = active;
	}

	public String getProviderCode() {
		return providerCode;
	}

	public void setProviderCode(String providerCode) {
		this.providerCode = providerCode;
	}

	public String getConfigJson() {
		return configJson;
	}

	public void setConfigJson(String configJson) {
		this.configJson = configJson;
	}

	public LocalDateTime getUpdatedAt() {
		return updatedAt;
	}

	public void setUpdatedAt(LocalDateTime updatedAt) {
		this.updatedAt = updatedAt;
	}

	public static ServiceProviderConfigBuilder builder() {
		return new ServiceProviderConfigBuilder();
	}

	public static class ServiceProviderConfigBuilder {
		private UUID id;
		private UUID providerId;
		private String environment;
		private Integer version;
		private boolean active;
		private String providerCode;
		private String configJson;
		private LocalDateTime updatedAt;

		public ServiceProviderConfigBuilder id(UUID id) {
			this.id = id;
			return this;
		}

		public ServiceProviderConfigBuilder providerId(UUID providerId) {
			this.providerId = providerId;
			return this;
		}

		public ServiceProviderConfigBuilder environment(String environment) {
			this.environment = environment;
			return this;
		}

		public ServiceProviderConfigBuilder version(Integer version) {
			this.version = version;
			return this;
		}

		public ServiceProviderConfigBuilder active(boolean active) {
			this.active = active;
			return this;
		}

		public ServiceProviderConfigBuilder providerCode(String providerCode) {
			this.providerCode = providerCode;
			return this;
		}

		public ServiceProviderConfigBuilder configJson(String configJson) {
			this.configJson = configJson;
			return this;
		}

		public ServiceProviderConfigBuilder updatedAt(LocalDateTime updatedAt) {
			this.updatedAt = updatedAt;
			return this;
		}

		public ServiceProviderConfig build() {
			return new ServiceProviderConfig(id, providerId, environment, version, active, providerCode, configJson,
					updatedAt);
		}
	}
}
