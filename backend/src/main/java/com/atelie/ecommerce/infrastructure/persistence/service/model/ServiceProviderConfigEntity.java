package com.atelie.ecommerce.infrastructure.persistence.service.model;

import java.time.LocalDateTime;
import java.util.UUID;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "service_provider_configs")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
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

	@Builder.Default
	@Column(name = "active", nullable = false)
	private boolean active = true;

	@jakarta.persistence.Transient
	private String providerCode;

    @PrePersist
    protected void onCreate() {
        if (id == null)
            id = UUID.randomUUID();
        if (updatedAt == null)
            updatedAt = LocalDateTime.now();
    }
}
