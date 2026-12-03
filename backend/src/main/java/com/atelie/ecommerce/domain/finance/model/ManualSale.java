package com.atelie.ecommerce.domain.finance.model;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Venda registrada fora da loja (feira, Instagram, WhatsApp, Mercado Livre...).
 *
 * <p>
 * Os dados do produto são um retrato do momento do lançamento: título, SKU,
 * rótulo da variante e imagem ficam congelados para que a história financeira
 * não mude quando o catálogo for renomeado ou reprecificado. Quando
 * {@code variantId} é nulo, trata-se de um produto externo, que não existe no
 * site.
 * </p>
 *
 * @param id              identificador único (nulo antes de salvar)
 * @param saleDate        data da venda no fuso America/Sao_Paulo
 * @param quantity        quantidade vendida (mínimo 1)
 * @param variantId       variante do catálogo vinculada, ou nulo para produto externo
 * @param productTitle    título do produto no momento da venda
 * @param productSku      SKU do produto no momento da venda (opcional)
 * @param variantLabel    rótulo da variante (cor/tamanho) no momento da venda
 * @param productImageUrl foto do produto no momento da venda (opcional)
 * @param unitPrice       preço unitário praticado
 * @param grossValue      valor bruto da venda (quantidade x preço unitário)
 * @param originId        origem/canal da venda
 * @param originName      nome da origem (preenchido nas leituras)
 * @param marginPercent   margem estimada em fração (0.5 = 50%)
 * @param estimatedProfit lucro estimado já arredondado
 * @param affectsStock    indica se a venda deve baixar o estoque da variante
 * @param stockApplied    indica se a baixa de estoque já foi efetivada
 * @param notes           observações livres
 * @param createdBy       identificador do usuário que lançou a venda
 * @param createdAt       instante do lançamento
 */
public record ManualSale(UUID id, LocalDate saleDate, Integer quantity, UUID variantId, String productTitle,
		String productSku, String variantLabel, String productImageUrl, BigDecimal unitPrice, BigDecimal grossValue,
		UUID originId, String originName, BigDecimal marginPercent, BigDecimal estimatedProfit, boolean affectsStock,
		boolean stockApplied, String notes, String createdBy, LocalDateTime createdAt) {
}
