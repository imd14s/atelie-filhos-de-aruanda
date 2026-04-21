package com.atelie.ecommerce.application.dto.cart;

import java.util.List;
import java.util.UUID;
import lombok.Builder;



@Builder
public record CartResponseDTO(
    UUID id,
    List<CartItemResponseDTO> items
) {}
