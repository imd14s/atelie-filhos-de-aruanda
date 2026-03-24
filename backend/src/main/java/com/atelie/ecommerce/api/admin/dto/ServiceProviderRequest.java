package com.atelie.ecommerce.api.admin.dto;

import com.atelie.ecommerce.domain.service.model.ServiceType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.util.UUID;

public record ServiceProviderRequest(
        @NotBlank(message = "Name is required") String name,
        @NotNull(message = "Service Type is required") ServiceType serviceType,
        @NotBlank(message = "Code is required") String code,
        @NotNull(message = "Priority is required") Integer priority,
        String driverKey,
        boolean healthEnabled,
        boolean enabled
) {
}
