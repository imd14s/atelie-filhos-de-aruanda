package com.atelie.ecommerce.application.dto.finance;

import java.math.BigDecimal;
import java.util.UUID;

import com.atelie.ecommerce.domain.finance.model.SalesChannelFee;
import com.atelie.ecommerce.domain.finance.model.SalesChannelFeeType;

/**
 * Resposta com uma taxa cobrada por um canal de venda.
 *
 * @param id          identificador da taxa
 * @param description descrição da taxa
 * @param feeType     tipo da taxa
 * @param percent     percentual em fração quando a taxa é percentual
 * @param amount      valor em dinheiro quando a taxa é fixa
 */
public record SalesChannelFeeResponse(UUID id, String description, SalesChannelFeeType feeType, BigDecimal percent,
		BigDecimal amount) {

	/**
	 * Converte o modelo de domínio para o DTO de resposta.
	 *
	 * @param channelFee modelo de domínio da taxa
	 * @return resposta pronta para serialização
	 */
	public static SalesChannelFeeResponse from(SalesChannelFee channelFee) {
		return new SalesChannelFeeResponse(channelFee.id(), channelFee.description(), channelFee.feeType(),
				channelFee.percent(), channelFee.amount());
	}
}
