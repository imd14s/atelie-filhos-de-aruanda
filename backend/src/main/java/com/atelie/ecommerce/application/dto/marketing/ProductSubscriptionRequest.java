package com.atelie.ecommerce.application.dto.marketing;

import java.util.UUID;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;



public record ProductSubscriptionRequest(
    @NotNull(message = "Product ID is required")
    UUID productId,

    @NotNull(message = "Frequency is required")
    @Min(value = 1, message = "Frequency must be at least 1 day")
    Integer frequencyDays
) {}
