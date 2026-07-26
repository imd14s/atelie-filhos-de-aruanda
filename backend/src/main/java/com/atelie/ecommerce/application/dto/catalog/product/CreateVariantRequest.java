package com.atelie.ecommerce.application.dto.catalog.product;

import java.math.BigDecimal;
import java.util.List;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

public record CreateVariantRequest(
		String sku, // Opcional (gera automático se nulo)
		String gtin, // Opcional (gera automático se nulo)
		@NotNull @PositiveOrZero BigDecimal price,
		@PositiveOrZero BigDecimal originalPrice, // Opcional — preço original (tabela cheia)
		@PositiveOrZero Integer initialStock,
		String color,
		String size,
		String title,
		@Size(max = 10000) String description,
		@PositiveOrZero BigDecimal weight,
		@PositiveOrZero BigDecimal height,
		@PositiveOrZero BigDecimal width,
		@PositiveOrZero BigDecimal length,
		List<MediaItem> media) {

	public record MediaItem(String url, String type, Boolean isCover, Integer sortOrder) {}
}
