package com.atelie.ecommerce.domain.finance.model;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

/**
 * Configuração única das taxas fixas da empresa usadas na precificação.
 *
 * <p>
 * Reúne os percentuais e custos que não pertencem ao produto, mas que precisam
 * existir para o funcionamento da loja: impostos (MEI/DAS), custo operacional
 * do site, taxa de pagamento/maquininha, perda e devolução e a margem padrão
 * aplicada às novas fichas.
 * </p>
 *
 * @param id                   identificador da configuração
 * @param defaultMarginPercent margem de lucro padrão em fração (0 a 1)
 * @param taxPercent           percentual de impostos em fração (0 a 1)
 * @param siteCost             custo fixo do site cobrado por venda
 * @param paymentFeePercent    percentual de taxa de pagamento em fração (0 a 1)
 * @param lossPercent          percentual de perda e devolução em fração (0 a 1)
 * @param createdAt            data de criação
 * @param updatedAt            data da última atualização
 */
public record PricingSettings(UUID id, BigDecimal defaultMarginPercent, BigDecimal taxPercent,
		BigDecimal siteCost, BigDecimal paymentFeePercent, BigDecimal lossPercent, OffsetDateTime createdAt,
		OffsetDateTime updatedAt) {

	/**
	 * Configuração inicial usada quando a empresa ainda não ajustou nenhum valor.
	 *
	 * <p>
	 * Os valores reproduzem a "TABELA DE GASTOS" da planilha de controle para
	 * manter a paridade dos preços já publicados.
	 * </p>
	 *
	 * @return configuração padrão da empresa
	 */
	public static PricingSettings defaults() {
		return new PricingSettings(null, new BigDecimal("0.50"), new BigDecimal("0.05"),
				new BigDecimal("1.20"), new BigDecimal("0.05"), new BigDecimal("0.03"), null, null);
	}
}
