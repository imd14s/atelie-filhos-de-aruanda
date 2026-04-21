package com.atelie.ecommerce.application.dto.cart;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import lombok.Builder;



@Builder
public record CartItemResponseDTO(
    UUID id,           // Product ID (esperado pelo frontend atual)
    String name,
    BigDecimal price,
    List<String> images,
    Integer quantity,
    String variantId
) {}
