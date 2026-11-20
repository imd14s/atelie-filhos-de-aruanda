package com.atelie.ecommerce.application.dto.promotion;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Dados de renomeação de uma promoção. O slug público não é alterado.
 *
 * @param name
 *            Novo nome da promoção.
 */
public record UpdatePromotionRequest(@NotBlank(message = "Informe o nome da promoção") @Size(max = 120) String name) {
}
