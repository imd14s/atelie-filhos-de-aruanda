package com.atelie.ecommerce.domain.finance.model;

/**
 * Tipo da taxa cobrada por um canal de venda.
 */
public enum SalesChannelFeeType {

	/**
	 * Taxa percentual sobre o preço de venda (comissão da plataforma).
	 */
	PERCENT,

	/**
	 * Taxa fixa em dinheiro cobrada por venda.
	 */
	FIXED
}
