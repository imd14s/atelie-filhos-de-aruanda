package com.atelie.ecommerce.application.dto.admin;

import com.atelie.ecommerce.domain.service.model.ServiceType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;



public record ServiceRoutingRuleRequest(
        @NotNull(message = "Service Type is required") ServiceType serviceType,
        @NotBlank(message = "Match JSON is required") String matchJson,
        @NotBlank(message = "Actions JSON is required") String actionsJson,
        @NotNull(message = "Priority is required") Integer priority,
        boolean enabled
) {
}
