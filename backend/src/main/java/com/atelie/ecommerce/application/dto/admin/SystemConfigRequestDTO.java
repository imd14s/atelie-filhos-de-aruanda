package com.atelie.ecommerce.application.dto.admin;

import jakarta.validation.constraints.NotBlank;



public record SystemConfigRequestDTO(
        @NotBlank(message = "configKey is required")
        String configKey,
        
        String configValue
) {}
