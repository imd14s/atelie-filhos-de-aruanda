package com.atelie.ecommerce.application.dto.finance;

import java.util.UUID;

import com.atelie.ecommerce.domain.finance.model.SalesOrigin;

/**
 * Representação de uma origem devolvida pela API.
 *
 * @param id     identificador da origem
 * @param name   nome do canal
 * @param active indica se está disponível para novos lançamentos
 */
public record SalesOriginResponse(UUID id, String name, boolean active) {

	/**
	 * Converte o modelo de domínio para a resposta da API.
	 *
	 * @param origin origem de domínio
	 * @return resposta pronta para serialização
	 */
	public static SalesOriginResponse from(SalesOrigin origin) {
		return new SalesOriginResponse(origin.id(), origin.name(), origin.active());
	}
}
