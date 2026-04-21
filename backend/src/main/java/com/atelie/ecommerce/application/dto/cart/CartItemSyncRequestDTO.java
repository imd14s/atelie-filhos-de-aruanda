package com.atelie.ecommerce.application.dto.cart;

import java.util.UUID;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;




public record CartItemSyncRequestDTO(
    @NotNull(message = "ID do produto é obrigatório")
    UUID id,
    
    UUID variantId,
    
    @NotNull(message = "Quantidade é obrigatória")
    @Min(value = 1, message = "Quantidade deve ser pelo menos 1")
    Integer quantity
) {}
