package com.atelie.ecommerce.domain.finance.model;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

/**
 * Item de estoque avulso (fora das variantes publicadas no catálogo).
 *
 * @param id              identificador do item
 * @param name            nome único do item avulso
 * @param unit            unidade de contagem (UNIDADE, GRAMA, ML, etc.)
 * @param quantity        saldo atual em estoque
 * @param minimumQuantity estoque mínimo para alerta visual
 * @param createdAt       data de criação
 * @param updatedAt       data da última atualização
 */
public record StockItem(UUID id, String name, String unit, BigDecimal quantity, BigDecimal minimumQuantity,
		OffsetDateTime createdAt, OffsetDateTime updatedAt) {
}
