package com.atelie.ecommerce.application.dto.checkout;

import java.util.UUID;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;



public record CheckoutItemRequest(
    @NotNull(message = "O ID do produto é obrigatório") UUID productId,
    UUID variantId,
    @NotNull(message = "A quantidade é obrigatória") @Min(value = 1, message = "Quantidade mínima é 1") Integer quantity
) {}
