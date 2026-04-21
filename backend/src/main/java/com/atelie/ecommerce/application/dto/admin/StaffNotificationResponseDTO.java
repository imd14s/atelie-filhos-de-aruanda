package com.atelie.ecommerce.application.dto.admin;

import java.util.UUID;



public record StaffNotificationResponseDTO(
    UUID id,
    UUID userId,
    String eventType,
    String description,
    boolean enabled
) {}
