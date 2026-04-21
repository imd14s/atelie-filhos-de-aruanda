package com.atelie.ecommerce.application.dto.inventory;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;



public record StockAlertConfigRequest(
    @NotNull(message = "Threshold is required")
    @Min(value = 0, message = "Threshold must be greater than or equal to 0")
    Integer threshold,
    
    @NotNull(message = "Enabled status is required")
    Boolean enabled,
    
    String emailNotification,
    
    Boolean sendPushNotification
) {}