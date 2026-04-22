package com.atelie.ecommerce.application.dto.marketing;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

/**
 * DTO para atualização das configurações de recuperação de carrinho abandonado.
 * Segue o padrão de Records para imutabilidade e clareza (CP-6.3).
 *
 * @param enabled
 *            Se a recuperação automática está ativa.
 * @param waitTimeHours
 *            Tempo de espera em horas antes de enviar o e-mail de recuperação.
 * @param templateId
 *            ID do template de e-mail a ser utilizado.
 */
public record AbandonedCartRequest(@NotNull(message = "O campo enabled é obrigatório") Boolean enabled,
		@NotNull(message = "O tempo de espera é obrigatório") @Min(value = 1, message = "O tempo de espera mínimo é 1 hora") Integer waitTimeHours,
		String templateId) {
}
