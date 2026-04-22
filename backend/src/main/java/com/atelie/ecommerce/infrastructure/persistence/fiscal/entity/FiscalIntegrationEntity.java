package com.atelie.ecommerce.infrastructure.persistence.fiscal.entity;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

import lombok.Getter;
import lombok.Setter;

import jakarta.persistence.*;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "fiscal_integrations")
@Getter
@Setter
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

    @PreUpdate
    public void onUpdate() {
        this.updatedAt = Instant.now();
    }

    // Compatibility getters/setters
    public UUID getId() {
        return integrationId;
    }

    public void setId(UUID integrationId) {
        this.integrationId = integrationId;
    }
}
