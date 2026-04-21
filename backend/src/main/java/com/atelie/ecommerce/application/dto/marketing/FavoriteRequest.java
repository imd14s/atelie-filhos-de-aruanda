package com.atelie.ecommerce.application.dto.marketing;

import jakarta.validation.constraints.NotNull;
import java.util.UUID;

  
  
/**
 * DTO para solicitação de favorito (adicionar/remover).
 */
public record FavoriteRequest(
    @NotNull(message = "O ID do produto é obrigatório")
    UUID productId,
    
    UUID variantId
) {}
