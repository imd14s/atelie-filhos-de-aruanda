package com.atelie.ecommerce.api.cart.dto;

import lombok.Builder;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

@Builder
public record CartItemResponseDTO(
    UUID id,           // Product ID (esperado pelo frontend atual)
    String name,
    BigDecimal price,
    List<String> images,
    Integer quantity,
    String variantId
) {}
