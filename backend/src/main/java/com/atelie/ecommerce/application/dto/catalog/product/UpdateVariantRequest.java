package com.atelie.ecommerce.application.dto.catalog.product;

import java.math.BigDecimal;
import java.util.List;

import jakarta.validation.constraints.PositiveOrZero;

/**
 * Request DTO for partially updating an existing product variant.
 * All fields are nullable — only non-null fields will be applied (PATCH semantics).
 *
 * @param title       variant display title
 * @param description variant description
 * @param sku         stock keeping unit code
 * @param gtin        global trade item number
 * @param originalPrice  original (full) price before discount; nullable — null means do not touch
 * @param price          selling price (must be zero or positive if provided)
 * @param stock          available stock count (must be zero or positive if provided)
 * @param weight      package weight in kg
 * @param height      package height in cm
 * @param width       package width in cm
 * @param length      package length in cm
 * @param color       variant color
 * @param size        variant size
 * @param active      whether the variant is active
 * @param isMain      whether this variant is the main/default one
 * @param media       full ordered list of media for the variant (replace semantics);
 *                    null means "do not touch existing media"
 */
public record UpdateVariantRequest(
        String title,
        String description,
        String sku,
        String gtin,
        @PositiveOrZero BigDecimal originalPrice,
        @PositiveOrZero BigDecimal price,
        @PositiveOrZero Integer stock,
        BigDecimal weight,
        BigDecimal height,
        BigDecimal width,
        BigDecimal length,
        String color,
        String size,
        Boolean active,
        Boolean isMain,
        List<MediaItem> media) {

    /**
     * Single media entry inside the variant's media list. Identified by url
     * since uploads come from POST /media which returns a URL.
     */
    public record MediaItem(String url, String type, Boolean isCover, Integer sortOrder) {}
}
