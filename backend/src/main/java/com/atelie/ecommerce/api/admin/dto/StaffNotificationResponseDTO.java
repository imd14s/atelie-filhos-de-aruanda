package com.atelie.ecommerce.api.admin.dto;

import java.util.UUID;

public record StaffNotificationResponseDTO(
    UUID id,
    UUID userId,
    String eventType,
    String description,
    boolean enabled
) {}
