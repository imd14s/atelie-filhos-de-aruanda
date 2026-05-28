package com.atelie.ecommerce.domain.service.model;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Modelo de domínio para Provedores de Serviço. Representa a entidade de
 * negócio independente de infraestrutura ou persistência.
 */
public class ServiceProvider {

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

    public ServiceProvider() {}

    public UUID getProviderId() { return providerId; }
    public void setProviderId(UUID providerId) { this.providerId = providerId; }
    public UUID getId() { return providerId; }
    public void setId(UUID id) { this.providerId = id; }
    public ServiceType getServiceType() { return serviceType; }
    public void setServiceType(ServiceType serviceType) { this.serviceType = serviceType; }
    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getTitle() { return getName(); }
    public void setTitle(String title) { setName(title); }
    public boolean isEnabled() { return enabled; }
    public void setEnabled(boolean enabled) { this.enabled = enabled; }
    public int getPriority() { return priority; }
    public void setPriority(int priority) { this.priority = priority; }
    public String getDriverKey() { return driverKey; }
    public void setDriverKey(String driverKey) { this.driverKey = driverKey; }
    public boolean isHealthEnabled() { return healthEnabled; }
    public void setHealthEnabled(boolean healthEnabled) { this.healthEnabled = healthEnabled; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }

    public static ServiceProviderBuilder builder() { return new ServiceProviderBuilder(); }

    public static class ServiceProviderBuilder {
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

        public ServiceProviderBuilder id(UUID id) { this.providerId = id; return this; }
        public ServiceProviderBuilder providerId(UUID providerId) { this.providerId = providerId; return this; }
        public ServiceProviderBuilder serviceType(ServiceType serviceType) { this.serviceType = serviceType; return this; }
        public ServiceProviderBuilder code(String code) { this.code = code; return this; }
        public ServiceProviderBuilder name(String name) { this.name = name; return this; }
        public ServiceProviderBuilder title(String title) { this.name = title; return this; }
        public ServiceProviderBuilder enabled(boolean enabled) { this.enabled = enabled; return this; }
        public ServiceProviderBuilder priority(int priority) { this.priority = priority; return this; }
        public ServiceProviderBuilder driverKey(String driverKey) { this.driverKey = driverKey; return this; }
        public ServiceProviderBuilder healthEnabled(boolean healthEnabled) { this.healthEnabled = healthEnabled; return this; }
        public ServiceProviderBuilder createdAt(LocalDateTime createdAt) { this.createdAt = createdAt; return this; }
        public ServiceProviderBuilder updatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; return this; }

        public ServiceProvider build() {
            ServiceProvider provider = new ServiceProvider();
            provider.setProviderId(providerId);
            provider.setServiceType(serviceType);
            provider.setCode(code);
            provider.setName(name);
            provider.setEnabled(enabled);
            provider.setPriority(priority);
            provider.setDriverKey(driverKey);
            provider.setHealthEnabled(healthEnabled);
            provider.setCreatedAt(createdAt);
            provider.setUpdatedAt(updatedAt);
            return provider;
        }
    }
}
