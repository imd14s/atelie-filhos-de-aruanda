package com.atelie.ecommerce.domain.catalog.product.dto;

import java.math.BigDecimal;

public record CreateVariantRequest(
    String sku,
    String gtin,
    BigDecimal price,
    Integer initialStock,
    String color,
    String size
) {}