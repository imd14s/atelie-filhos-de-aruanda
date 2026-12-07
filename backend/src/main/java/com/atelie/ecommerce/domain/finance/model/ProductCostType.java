package com.atelie.ecommerce.domain.finance.model;

/**
 * Origem do custo de um produto do catálogo.
 */
public enum ProductCostType {

	/** Produzido pela loja: custo vem da ficha de precificação. */
	PRODUCTION,
	/** Comprado para revenda: custo de compra por unidade. */
	RESALE
}
