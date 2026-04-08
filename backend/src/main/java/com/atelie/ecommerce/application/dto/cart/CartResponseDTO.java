package com.atelie.ecommerce.application.dto.cart;

import lombok.Builder;
import java.util.List;
import java.util.UUID;

@Builder
public record CartResponseDTO(
    UUID id,
    List<CartItemResponseDTO> items
) {}
