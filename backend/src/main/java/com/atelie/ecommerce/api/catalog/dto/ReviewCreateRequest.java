package com.atelie.ecommerce.api.catalog.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import java.util.List;
import java.util.UUID;

public record ReviewCreateRequest(
    @NotNull(message = "O ID do produto é obrigatório")
    UUID productId,
    
    @NotNull(message = "O ID do pedido é obrigatório")
    UUID orderId,
    
    @NotNull(message = "A nota é obrigatória")
    @Min(1) @Max(5)
    Integer rating,
    
    String comment,
    
    List<ReviewMediaRequest> media
) {}
