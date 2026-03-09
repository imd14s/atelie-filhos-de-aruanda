package com.atelie.ecommerce.api.admin.dto;

import jakarta.validation.constraints.NotBlank;

public record SystemConfigRequestDTO(
        @NotBlank(message = "configKey is required")
        String configKey,
        
        String configValue
) {}
