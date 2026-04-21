package com.atelie.ecommerce.application.dto.inventory;

import java.util.UUID;



public record StockAlertConfigResponse(
    UUID tenantId,
    int threshold,
    boolean enabled,
    String emailNotification,
    boolean sendPushNotification,
    String updatedAt
) {}