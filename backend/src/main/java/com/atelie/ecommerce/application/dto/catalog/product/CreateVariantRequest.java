package com.atelie.ecommerce.application.dto.catalog.product;

import java.math.BigDecimal;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

public record CreateVariantRequest(String sku, // Opcional (gera automático se nulo)
		String gtin, // Opcional (gera automático se nulo)
		@NotNull @PositiveOrZero BigDecimal price,
		@PositiveOrZero BigDecimal originalPrice, // Opcional — preço original (tabela cheia)
		@PositiveOrZero Integer initialStock, String color, String size) {
}
