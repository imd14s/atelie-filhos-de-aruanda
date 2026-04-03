package com.atelie.ecommerce.api.admin.dto;

import java.util.UUID;

public record TenantResponseDTO(
    UUID id,
    String name,
    String slug,
    boolean active
) {}
