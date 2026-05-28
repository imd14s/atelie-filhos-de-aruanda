package com.atelie.ecommerce.infrastructure.persistence.service.model;

import java.time.LocalDateTime;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import jakarta.persistence.Transient;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "service_provider_configs")
public class ServiceProviderConfigEntity {

	@Id
	private UUID id;

	@Column(name = "provider_id")
	private UUID providerId;

	@Column(name = "environment", nullable = false, length = 20)
	private String environment;

	@JdbcTypeCode(SqlTypes.JSON)
	@Column(name = "config_json", nullable = false)
	private String configJson;

	@Column(name = "version", nullable = false)
	private int version;

	@Column(name = "updated_at")
	private LocalDateTime updatedAt;

	@Column(name = "active", nullable = false)
	private boolean active = true;

	@Transient
	private String providerCode;

	public ServiceProviderConfigEntity() {
	}

	public ServiceProviderConfigEntity(UUID id, UUID providerId, String environment, String configJson, int version,
			LocalDateTime updatedAt, boolean active, String providerCode) {
		this.id = id;
		this.providerId = providerId;
		this.environment = environment;
		this.configJson = configJson;
		this.version = version;
		this.updatedAt = updatedAt;
		this.active = active;
		this.providerCode = providerCode;
	}

	@PrePersist
	protected void onCreate() {
		if (id == null)
			id = UUID.randomUUID();
		if (updatedAt == null)
			updatedAt = LocalDateTime.now();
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

	public String getConfigJson() {
		return configJson;
	}

	public void setConfigJson(String configJson) {
		this.configJson = configJson;
	}

	public int getVersion() {
		return version;
	}

	public void setVersion(int version) {
		this.version = version;
	}

	public LocalDateTime getUpdatedAt() {
		return updatedAt;
	}

	public void setUpdatedAt(LocalDateTime updatedAt) {
		this.updatedAt = updatedAt;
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

	public static ServiceProviderConfigEntityBuilder builder() {
		return new ServiceProviderConfigEntityBuilder();
	}

	public static class ServiceProviderConfigEntityBuilder {
		private UUID id;
		private UUID providerId;
		private String environment;
		private String configJson;
		private int version;
		private LocalDateTime updatedAt;
		private boolean active = true;
		private String providerCode;

		public ServiceProviderConfigEntityBuilder id(UUID id) {
			this.id = id;
			return this;
		}

		public ServiceProviderConfigEntityBuilder providerId(UUID providerId) {
			this.providerId = providerId;
			return this;
		}

		public ServiceProviderConfigEntityBuilder environment(String environment) {
			this.environment = environment;
			return this;
		}

		public ServiceProviderConfigEntityBuilder configJson(String configJson) {
			this.configJson = configJson;
			return this;
		}

		public ServiceProviderConfigEntityBuilder version(int version) {
			this.version = version;
			return this;
		}

		public ServiceProviderConfigEntityBuilder updatedAt(LocalDateTime updatedAt) {
			this.updatedAt = updatedAt;
			return this;
		}

		public ServiceProviderConfigEntityBuilder active(boolean active) {
			this.active = active;
			return this;
		}

		public ServiceProviderConfigEntityBuilder providerCode(String providerCode) {
			this.providerCode = providerCode;
			return this;
		}

		public ServiceProviderConfigEntity build() {
			return new ServiceProviderConfigEntity(id, providerId, environment, configJson, version, updatedAt, active,
					providerCode);
		}
	}
}
