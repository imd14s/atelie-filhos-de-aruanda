package com.atelie.ecommerce.domain.finance.model;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

/**
 * Pedido pago do site com os itens, para calcular o lucro real. A receita é o
 * total dos itens menos o desconto (cupom/PIX); o frete fica fora porque o
 * valor cobrado do cliente repassa o frete pago.
 *
 * @param orderId    pedido
 * @param createdAt  criação do pedido (define o custo vigente)
 * @param saleDate   dia da venda no fuso de São Paulo
 * @param itemsTotal soma dos itens (VGV do pedido)
 * @param discount   desconto concedido
 * @param items      itens vendidos
 */
public record SiteOrderSale(UUID orderId, OffsetDateTime createdAt, LocalDate saleDate, BigDecimal itemsTotal,
		BigDecimal discount, List<Item> items) {

	/**
	 * Item vendido.
	 *
	 * @param variantId variante (nula se o produto foi removido do catálogo)
	 * @param quantity  quantidade
	 */
	public record Item(UUID variantId, int quantity) {
	}

	/**
	 * Receita usada no lucro: itens − desconto, nunca negativa.
	 *
	 * @return receita
	 */
	public BigDecimal revenue() {
		BigDecimal total = itemsTotal == null ? BigDecimal.ZERO : itemsTotal;
		BigDecimal netRevenue = total.subtract(discount == null ? BigDecimal.ZERO : discount);
		return netRevenue.signum() < 0 ? BigDecimal.ZERO : netRevenue;
	}

	/**
	 * Unidades vendidas no pedido.
	 *
	 * @return soma das quantidades
	 */
	public int totalUnits() {
		return items == null ? 0 : items.stream().mapToInt(Item::quantity).sum();
	}
}
