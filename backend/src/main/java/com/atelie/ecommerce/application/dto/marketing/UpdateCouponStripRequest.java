package com.atelie.ecommerce.application.dto.marketing;

import java.util.UUID;

import jakarta.validation.constraints.NotNull;

/**
 * Requisicao de atualizacao da faixa de cupom da loja.
 *
 * @param enabled
 *            Indica se a faixa deve ser exibida na loja.
 * @param couponId
 *            Id do cupom selecionado para a faixa. {@code null} limpa a
 *            selecao. Ao desligar a faixa, a selecao e limpa automaticamente.
 */
public record UpdateCouponStripRequest(
		@NotNull(message = "O estado da faixa de cupom é obrigatório")
		Boolean enabled,
		UUID couponId) {
}
