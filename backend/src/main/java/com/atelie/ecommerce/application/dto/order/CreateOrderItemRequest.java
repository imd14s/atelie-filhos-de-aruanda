package com.atelie.ecommerce.application.dto.order;

import java.util.UUID;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record CreateOrderItemRequest(@NotNull UUID productId, UUID variantId, // Novo campo opcional (se produto tiver
																				// variação, é obrigatório na lógica)
		@NotNull @Min(1) Integer quantity) {
}
