package com.atelie.ecommerce.api.cart.dto;

import lombok.Builder;
import java.util.List;
import java.util.UUID;

@Builder
public record CartResponseDTO(
    UUID id,
    List<CartItemResponseDTO> items
) {}
