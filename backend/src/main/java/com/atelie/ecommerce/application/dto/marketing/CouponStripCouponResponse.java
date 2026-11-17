package com.atelie.ecommerce.application.dto.marketing;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Dados de exibicao do cupom selecionado para a faixa da loja. Expose apenas o
 * necessario para a vitrine (codigo, desconto e valor minimo de compra).
 *
 * @param id
 *            Id do cupom.
 * @param code
 *            Codigo do cupom.
 * @param discountType
 *            Tipo do desconto ({@code PERCENTAGE} ou {@code FIXED}).
 * @param discountValue
 *            Valor do desconto (percentual ou valor fixo).
 * @param minPurchaseValue
 *            Valor minimo de compra exigido pelo cupom.
 * @param expiresAt
 *            Data de expiracao do cupom.
 */
public record CouponStripCouponResponse(
		UUID id,
		String code,
		String discountType,
		BigDecimal discountValue,
		BigDecimal minPurchaseValue,
		LocalDateTime expiresAt) {
}
