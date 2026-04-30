package com.atelie.ecommerce.infrastructure.persistence.service.model;

import java.time.LocalDateTime;
import java.util.UUID;

import lombok.*;

import jakarta.persistence.*;

import com.atelie.ecommerce.domain.service.model.ServiceType;

@Entity
@Table(name = "service_providers", uniqueConstraints = @UniqueConstraint(name = "ux_service_providers_type_code", columnNames = {
		"service_type", "code"}))

public class ServiceProviderEntity {
    public ServiceProviderEntity() {}
 
 	@Id
 	@Column(name = "id")
 	private UUID providerId;

 	@Column(name = "service_type", nullable = false, length = 40)
 	@Enumerated(EnumType.STRING)
 	private ServiceType serviceType;

 	@Column(name = "code", nullable = false, length = 80)
 	private String code;

 	@Column(name = "name", nullable = false, length = 160)
 	private String name;

 	@Column(name = "enabled", nullable = false)
 	private boolean enabled;

 	@Column(name = "priority", nullable = false)
 	private int priority;

 	public static ServiceProviderEntityBuilder builder() {
 		return new ServiceProviderEntityBuilder();
 	}

 	public static class ServiceProviderEntityBuilder {
        private UUID providerId;
        private ServiceType serviceType;
        private String code;
        private String name;
        private boolean enabled;
        private int priority;
        private String driverKey;
        private boolean healthEnabled;
        private LocalDateTime createdAt;
        private LocalDateTime updatedAt;

 		public ServiceProviderEntityBuilder id(UUID id) {
 			this.providerId = id;
 			return this;
 		}
        public ServiceProviderEntityBuilder providerId(UUID providerId) { this.providerId = providerId; return this; }
        public ServiceProviderEntityBuilder serviceType(ServiceType serviceType) { this.serviceType = serviceType; return this; }
        public ServiceProviderEntityBuilder code(String code) { this.code = code; return this; }
        public ServiceProviderEntityBuilder name(String name) { this.name = name; return this; }
        public ServiceProviderEntityBuilder enabled(boolean enabled) { this.enabled = enabled; return this; }
        public ServiceProviderEntityBuilder priority(int priority) { this.priority = priority; return this; }
        public ServiceProviderEntityBuilder driverKey(String driverKey) { this.driverKey = driverKey; return this; }
        public ServiceProviderEntityBuilder healthEnabled(boolean healthEnabled) { this.healthEnabled = healthEnabled; return this; }
        public ServiceProviderEntityBuilder createdAt(LocalDateTime createdAt) { this.createdAt = createdAt; return this; }
        public ServiceProviderEntityBuilder updatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; return this; }

        public ServiceProviderEntity build() {
            ServiceProviderEntity entity = new ServiceProviderEntity();
            entity.setId(providerId);
            entity.setServiceType(serviceType);
            entity.setCode(code);
            entity.setName(name);
            entity.setEnabled(enabled);
            entity.setPriority(priority);
            entity.setDriverKey(driverKey);
            entity.setHealthEnabled(healthEnabled);
            entity.setCreatedAt(createdAt);
            entity.setUpdatedAt(updatedAt);
            return entity;
        }
 	}

	@Column(name = "driver_key", nullable = false, length = 160)
	private String driverKey;

	@Column(name = "health_enabled", nullable = false)
	private boolean healthEnabled;

	@Column(name = "created_at", nullable = false)
	private LocalDateTime createdAt;

	@Column(name = "updated_at", nullable = false)
	private LocalDateTime updatedAt;

    // BLINDAGEM: Garante todos os padrões de getter possíveis
    public UUID getId() {
        return providerId;
    }

	public com.atelie.ecommerce.domain.service.model.ServiceType getServiceType() {
		return serviceType;
	}

	public String getCode() {
		return code;
	}

	public String getName() {
		return name;
	}

	public boolean isEnabled() {
		return enabled;
	}

	public boolean getEnabled() {
		return enabled;
	}

	public int getPriority() {
		return priority;
	}

	public String getDriverKey() {
		return driverKey;
	}

	public boolean isHealthEnabled() {
		return healthEnabled;
	}

	public boolean getHealthEnabled() {
		return healthEnabled;
	}

	public LocalDateTime getCreatedAt() {
		return createdAt;
	}

	public LocalDateTime getUpdatedAt() {
		return updatedAt;
	}

    public void setId(UUID providerId) {
        this.providerId = providerId;
    }

	public void setServiceType(ServiceType serviceType) {
		this.serviceType = serviceType;
	}

	public void setCode(String code) {
		this.code = code;
	}

	public void setName(String name) {
		this.name = name;
	}

	public void setEnabled(boolean enabled) {
		this.enabled = enabled;
	}

	public void setPriority(int priority) {
		this.priority = priority;
	}

	public void setDriverKey(String driverKey) {
		this.driverKey = driverKey;
	}

	public void setHealthEnabled(boolean healthEnabled) {
		this.healthEnabled = healthEnabled;
	}

	public void setCreatedAt(LocalDateTime createdAt) {
		this.createdAt = createdAt;
	}

	public void setUpdatedAt(LocalDateTime updatedAt) {
		this.updatedAt = updatedAt;
	}
}
