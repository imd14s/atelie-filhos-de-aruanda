package com.atelie.ecommerce.infrastructure.persistence.fiscal.entity;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "fiscal_integrations")
public class FiscalIntegrationEntity {

	@Id
	@GeneratedValue(strategy = GenerationType.UUID)
	@Column(name = "id")
	private UUID integrationId;

	@Column(name = "provider_name", nullable = false, unique = true)
	private String providerName;

	@Column(name = "api_url")
	private String apiUrl;

	@JdbcTypeCode(SqlTypes.JSON)
	@Column(name = "settings_json")
	private Map<String, Object> settings;

	private boolean active;

	@Column(name = "created_at", nullable = false, updatable = false)
	private Instant createdAt = Instant.now();

	@Column(name = "updated_at", nullable = false)
	private Instant updatedAt = Instant.now();

	public FiscalIntegrationEntity() {
	}

	@PreUpdate
	public void onUpdate() {
		this.updatedAt = Instant.now();
	}

	public UUID getIntegrationId() {
		return integrationId;
	}

	public void setIntegrationId(UUID integrationId) {
		this.integrationId = integrationId;
	}

	public String getProviderName() {
		return providerName;
	}

	public void setProviderName(String providerName) {
		this.providerName = providerName;
	}

	public String getApiUrl() {
		return apiUrl;
	}

	public void setApiUrl(String apiUrl) {
		this.apiUrl = apiUrl;
	}

	public Map<String, Object> getSettings() {
		return settings;
	}

	public void setSettings(Map<String, Object> settings) {
		this.settings = settings;
	}

	public boolean isActive() {
		return active;
	}

	public void setActive(boolean active) {
		this.active = active;
	}

	public Instant getCreatedAt() {
		return createdAt;
	}

	public void setCreatedAt(Instant createdAt) {
		this.createdAt = createdAt;
	}

	public Instant getUpdatedAt() {
		return updatedAt;
	}

	public void setUpdatedAt(Instant updatedAt) {
		this.updatedAt = updatedAt;
	}

	// Compatibility getters/setters
	public UUID getId() {
		return integrationId;
	}

	public void setId(UUID integrationId) {
		this.integrationId = integrationId;
	}
}
