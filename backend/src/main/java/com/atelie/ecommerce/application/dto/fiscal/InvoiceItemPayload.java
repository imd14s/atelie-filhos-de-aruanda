package com.atelie.ecommerce.application.dto.fiscal;

import java.math.BigDecimal;
import java.util.UUID;

import jakarta.validation.constraints.Size;

/**
 * Item da nota.
 *
 * @param variantId   variante do produto (quando houver)
 * @param code        código do produto (SKU)
 * @param description descrição
 * @param gtin        código de barras
 * @param ncmCode     NCM (8 dígitos)
 * @param quantity    quantidade
 * @param unitPrice   valor unitário
 */
public record InvoiceItemPayload(UUID variantId, @Size(max = 60, message = "Código com no máximo 60 caracteres") String code,
		@Size(max = 120, message = "Descrição com no máximo 120 caracteres") String description,
		@Size(max = 14, message = "GTIN inválido") String gtin, @Size(max = 10, message = "NCM inválido") String ncmCode,
		BigDecimal quantity, BigDecimal unitPrice) {
}
