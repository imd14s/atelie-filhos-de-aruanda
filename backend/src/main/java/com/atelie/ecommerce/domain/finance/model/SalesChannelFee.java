package com.atelie.ecommerce.domain.finance.model;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * Taxa cobrada por um canal de venda.
 *
 * @param id          identificador da taxa
 * @param description descrição da taxa (comissão, taxa fixa, embalagem, etc.)
 * @param feeType     tipo da taxa (percentual ou fixa)
 * @param percent     percentual em fração (0 a 1) quando a taxa é percentual
 * @param amount      valor em dinheiro quando a taxa é fixa
 */
public record SalesChannelFee(UUID id, String description, SalesChannelFeeType feeType, BigDecimal percent,
		BigDecimal amount) {

	/**
	 * Percentual da taxa tratado como zero quando ausente.
	 *
	 * @return percentual em fração
	 */
	public BigDecimal percentValue() {
		return percent == null ? BigDecimal.ZERO : percent;
	}

	/**
	 * Valor fixo da taxa tratado como zero quando ausente.
	 *
	 * @return valor em dinheiro
	 */
	public BigDecimal amountValue() {
		return amount == null ? BigDecimal.ZERO : amount;
	}
}
