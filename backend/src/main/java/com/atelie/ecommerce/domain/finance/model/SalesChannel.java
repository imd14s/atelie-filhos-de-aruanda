package com.atelie.ecommerce.domain.finance.model;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

/**
 * Canal de venda com as taxas praticadas pela empresa.
 *
 * <p>
 * Cada canal (Mercado Livre, TikTok, Shopee, revenda, etc.) possui uma lista
 * livre de taxas. As taxas percentuais são somadas na taxa variável do cálculo
 * de preço e as taxas fixas entram como custo adicional por venda.
 * </p>
 *
 * @param id        identificador do canal
 * @param name      nome do canal
 * @param active    indica se o canal participa das sugestões de preço
 * @param notes     observações livres
 * @param fees      taxas cadastradas no canal
 * @param createdAt data de criação
 * @param updatedAt data da última atualização
 */
public record SalesChannel(UUID id, String name, boolean active, String notes, List<SalesChannelFee> fees,
		OffsetDateTime createdAt, OffsetDateTime updatedAt) {

	/**
	 * Soma das taxas percentuais do canal.
	 *
	 * @return percentual total em fração (0 a 1)
	 */
	public BigDecimal totalPercentFees() {
		return totalFees(true);
	}

	/**
	 * Soma das taxas fixas do canal.
	 *
	 * @return valor total em dinheiro por venda
	 */
	public BigDecimal totalFixedFees() {
		return totalFees(false);
	}

	/**
	 * Soma as taxas do canal filtrando pelo tipo.
	 *
	 * @param percentFees true para somar percentuais, false para somar valores fixos
	 * @return total das taxas do tipo solicitado
	 */
	private BigDecimal totalFees(boolean percentFees) {
		BigDecimal total = BigDecimal.ZERO;
		if (fees != null) {
			for (SalesChannelFee channelFee : fees) {
				if (channelFee == null || channelFee.feeType() == null) {
					continue;
				}
				boolean isPercentFee = channelFee.feeType() == SalesChannelFeeType.PERCENT;
				if (isPercentFee == percentFees) {
					total = total.add(percentFees ? channelFee.percentValue() : channelFee.amountValue());
				}
			}
		}
		return total;
	}
}
