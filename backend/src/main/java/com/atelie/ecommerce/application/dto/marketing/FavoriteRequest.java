package com.atelie.ecommerce.application.dto.marketing;


import java.util.UUID;
import jakarta.validation.constraints.NotNull;
/**
 * DTO para solicitação de favorito (adicionar/remover).
 */
public record FavoriteRequest(
    @NotNull(message = "O ID do produto é obrigatório")
    UUID productId,
    
    UUID variantId
) {}
