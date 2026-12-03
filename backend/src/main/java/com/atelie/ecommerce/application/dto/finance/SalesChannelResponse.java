package com.atelie.ecommerce.application.dto.finance;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

import com.atelie.ecommerce.domain.finance.model.SalesChannel;

/**
 * Resposta com um canal de venda e suas taxas.
 *
 * @param id              identificador do canal
 * @param name            nome do canal
 * @param active          indica se o canal participa das sugestões de preço
 * @param notes           observações livres
 * @param fees            taxas cadastradas no canal
 * @param totalPercentFees soma das taxas percentuais do canal
 * @param totalFixedFees   soma das taxas fixas do canal
 * @param updatedAt       última atualização
 */
public record SalesChannelResponse(UUID id, String name, boolean active, String notes,
		List<SalesChannelFeeResponse> fees, BigDecimal totalPercentFees, BigDecimal totalFixedFees,
		OffsetDateTime updatedAt) {

	/**
	 * Converte o modelo de domínio para o DTO de resposta.
	 *
	 * @param channel modelo de domínio do canal
	 * @return resposta pronta para serialização
	 */
	public static SalesChannelResponse from(SalesChannel channel) {
		List<SalesChannelFeeResponse> feeResponses = channel.fees().stream()
				.map(SalesChannelFeeResponse::from)
				.toList();
		return new SalesChannelResponse(channel.id(), channel.name(), channel.active(), channel.notes(),
				feeResponses, channel.totalPercentFees(), channel.totalFixedFees(), channel.updatedAt());
	}
}
