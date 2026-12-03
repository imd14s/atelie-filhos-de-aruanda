package com.atelie.ecommerce.domain.finance.model;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

/**
 * Insumo utilizado na composição de custos e fichas de precificação.
 *
 * @param id              identificador do insumo
 * @param name            nome único do insumo
 * @param packageQuantity quantidade contida na embalagem comprada
 * @param unit            unidade de medida (GRAMA, ML, UNIDADE, etc.)
 * @param packagePrice    preço pago pela embalagem
 * @param active          indica se o insumo está ativo para novas fichas
 * @param createdAt       data de criação
 * @param updatedAt       data da última atualização
 */
public record Supply(UUID id, String name, BigDecimal packageQuantity, String unit, BigDecimal packagePrice,
		boolean active, OffsetDateTime createdAt, OffsetDateTime updatedAt) {
}
