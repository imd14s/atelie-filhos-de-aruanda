package com.atelie.ecommerce.api.cart.dto;

import lombok.Builder;
import java.util.List;
import java.util.UUID;
import java.math.BigDecimal;

@Builder
public record CartResponseDTO(
    UUID id,
    List<CartItemResponseDTO> items
) {}
