package com.atelie.ecommerce.domain.admin.dto;

import com.atelie.ecommerce.domain.service.model.ServiceType;

public record ServiceProviderRequest(
    String name,
    ServiceType serviceType,
    String code,
    Integer priority,
    String driverKey,
    boolean healthEnabled,
    boolean enabled
) {
    public static ServiceProviderRequest fromApiRequest(com.atelie.ecommerce.api.admin.dto.ServiceProviderRequest api) {
        return new ServiceProviderRequest(
            api.name(),
            api.serviceType(),
            api.code(),
            api.priority(),
            api.driverKey(),
            api.healthEnabled(),
            api.enabled()
        );
    }
}