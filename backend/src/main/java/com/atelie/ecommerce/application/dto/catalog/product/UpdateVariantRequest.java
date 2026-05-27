package com.atelie.ecommerce.application.dto.catalog.product;

import java.math.BigDecimal;

import jakarta.validation.constraints.PositiveOrZero;

/**
 * Request DTO for partially updating an existing product variant.
 * All fields are nullable — only non-null fields will be applied (PATCH semantics).
 *
 * @param title       variant display title
 * @param description variant description
 * @param sku         stock keeping unit code
 * @param gtin        global trade item number
 * @param price       selling price (must be zero or positive if provided)
 * @param stock       available stock count (must be zero or positive if provided)
 * @param weight      package weight in kg
 * @param height      package height in cm
 * @param width       package width in cm
 * @param length      package length in cm
 * @param color       variant color
 * @param size        variant size
 * @param active      whether the variant is active
 * @param isMain      whether this variant is the main/default one
 */
public record UpdateVariantRequest(
        String title,
        String description,
        String sku,
        String gtin,
        @PositiveOrZero BigDecimal price,
        @PositiveOrZero Integer stock,
        BigDecimal weight,
        BigDecimal height,
        BigDecimal width,
        BigDecimal length,
        String color,
        String size,
        Boolean active,
        Boolean isMain) {
}
