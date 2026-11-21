package com.atelie.ecommerce.application.dto.promotion;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Dados necessários para criar uma promoção.
 *
 * @param name
 *            Nome da promoção, usado como título do carrossel na loja.
 */
public record CreatePromotionRequest(@NotBlank(message = "Informe o nome da promoção") @Size(max = 120) String name) {
}
