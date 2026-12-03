package com.atelie.ecommerce.application.dto.finance;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.OffsetDateTime;
import java.util.UUID;

import com.atelie.ecommerce.domain.finance.model.StockItem;

/**
 * Dados de resposta de um item avulso de estoque.
 *
 * @param id              identificador do item
 * @param name            nome do item
 * @param unit            unidade de medida
 * @param quantity        saldo atual
 * @param minimumQuantity limite mínimo de alerta
 * @param lowStock        indica se o saldo está igual ou abaixo do mínimo
 * @param updatedAt       data da última atualização
 */
public record StockItemResponse(UUID id, String name, String unit, BigDecimal quantity, BigDecimal minimumQuantity,
		boolean lowStock, OffsetDateTime updatedAt) {

	/** Escala fixa usada pelas quantidades de estoque no banco de dados. */
	private static final int QUANTITY_SCALE = 3;

	/**
	 * Converte o modelo de domínio de item avulso para o DTO de resposta.
	 *
	 * @param stockItem modelo de domínio
	 * @return resposta pronta para serialização
	 */
	public static StockItemResponse from(StockItem stockItem) {
		boolean lowStock = stockItem.quantity().compareTo(stockItem.minimumQuantity()) <= 0;
		return new StockItemResponse(stockItem.id(), stockItem.name(), stockItem.unit(),
				stockItem.quantity().setScale(QUANTITY_SCALE, RoundingMode.HALF_UP),
				stockItem.minimumQuantity().setScale(QUANTITY_SCALE, RoundingMode.HALF_UP), lowStock,
				stockItem.updatedAt());
	}
}
