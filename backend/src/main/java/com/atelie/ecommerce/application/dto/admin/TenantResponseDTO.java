package com.atelie.ecommerce.application.dto.admin;

import java.util.UUID;



public record TenantResponseDTO(
    UUID id,
    String name,
    String slug,
    boolean active
) {}
