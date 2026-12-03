package com.atelie.ecommerce.domain.finance.gateway;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.atelie.ecommerce.domain.finance.model.SalesChannel;

/**
 * Porta de acesso aos canais de venda e suas taxas.
 */
public interface SalesChannelGateway {

	/**
	 * Lista todos os canais cadastrados em ordem alfabética.
	 *
	 * @return lista de canais com suas taxas
	 */
	List<SalesChannel> findAllOrderByName();

	/**
	 * Lista os canais ativos com suas taxas.
	 *
	 * @return lista de canais ativos
	 */
	List<SalesChannel> findAllActive();

	/**
	 * Busca um canal pelo identificador.
	 *
	 * @param channelId identificador do canal
	 * @return canal encontrado ou vazio
	 */
	Optional<SalesChannel> findById(UUID channelId);

	/**
	 * Busca um canal pelo nome ignorando maiúsculas e minúsculas.
	 *
	 * @param name nome do canal
	 * @return canal encontrado ou vazio
	 */
	Optional<SalesChannel> findByNameIgnoreCase(String name);

	/**
	 * Grava um canal com a lista de taxas informada.
	 *
	 * @param channel canal a persistir
	 * @return canal persistido
	 */
	SalesChannel save(SalesChannel channel);

	/**
	 * Remove um canal e suas taxas.
	 *
	 * @param channelId identificador do canal
	 */
	void deleteById(UUID channelId);
}
