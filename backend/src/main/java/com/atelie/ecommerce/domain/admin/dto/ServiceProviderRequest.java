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
) {}