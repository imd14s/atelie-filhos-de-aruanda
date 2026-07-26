package com.atelie.ecommerce.domain.shipping.model;

import java.util.UUID;

/**
 * Value Object representing a shipping item in the domain layer.
 * Used by application services to pass item data for shipping quotes
 * without depending on application DTOs.
 *
 * @param productId The product UUID
 * @param quantity  The quantity of the product
 */
public record ShippingItemVO(UUID productId, Integer quantity) {
}
