package com.atelie.ecommerce.domain.catalog.product.dto;

import java.math.BigDecimal;

public record CreateVariantRequest(
    String sku,
    String gtin,
    BigDecimal price,
    Integer initialStock,
    String color,
    String size
) {
    public static CreateVariantRequest fromApiRequest(com.atelie.ecommerce.api.catalog.product.dto.CreateVariantRequest api) {
        return new CreateVariantRequest(
            api.sku(),
            api.gtin(),
            api.price(),
            api.initialStock(),
            api.color(),
            api.size()
        );
    }
}