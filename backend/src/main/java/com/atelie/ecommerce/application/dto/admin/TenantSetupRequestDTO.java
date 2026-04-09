package com.atelie.ecommerce.application.dto.admin;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record TenantSetupRequestDTO(
    @NotBlank(message = "Store name is required")
    @Size(min = 2, max = 100, message = "Store name must be between 2 and 100 characters")
    String name,
    
    @Size(max = 500, message = "Description cannot exceed 500 characters")
    String description,
    
    @Size(max = 255, message = "Address cannot exceed 255 characters")
    String address,
    
    @Size(max = 100, message = "City cannot exceed 100 characters")
    String city,
    
    @Size(max = 20, message = "Phone cannot exceed 20 characters")
    String phone,
    
    String logoUrl
) {}