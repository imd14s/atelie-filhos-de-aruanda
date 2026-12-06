package com.atelie.ecommerce.domain.fiscal.model;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * Item (produto) da NF-e.
 *
 * @param variantId   variante do catálogo, quando existir (usada para lembrar o
 *                    NCM)
 * @param code        código do produto (SKU)
 * @param description descrição do produto
 * @param gtin        código de barras GTIN/EAN (opcional; ausente vira "SEM
 *                    GTIN")
 * @param ncmCode     NCM com 8 dígitos
 * @param quantity    quantidade vendida
 * @param unitPrice   valor unitário
 */
public record InvoiceItem(UUID variantId, String code, String description, String gtin, String ncmCode,
		BigDecimal quantity, BigDecimal unitPrice) {

	/**
	 * Calcula o valor bruto do item (quantidade x valor unitário).
	 *
	 * @return valor bruto com 2 casas decimais
	 */
	public BigDecimal grossValue() {
		if (quantity == null || unitPrice == null) {
			return BigDecimal.ZERO;
		}
		return quantity.multiply(unitPrice).setScale(2, java.math.RoundingMode.HALF_UP);
	}
}
