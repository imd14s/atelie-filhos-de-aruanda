package com.atelie.ecommerce.domain.finance.gateway;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.atelie.ecommerce.domain.finance.model.SalesOrigin;

/**
 * Porta de persistência das origens de venda e despesa.
 */
public interface SalesOriginGateway {

	/**
	 * Lista todas as origens em ordem alfabética.
	 *
	 * @return origens cadastradas
	 */
	List<SalesOrigin> findAll();

	/**
	 * Busca uma origem pelo identificador.
	 *
	 * @param id identificador da origem
	 * @return origem encontrada, se existir
	 */
	Optional<SalesOrigin> findById(UUID id);

	/**
	 * Busca uma origem pelo nome exato.
	 *
	 * @param name nome da origem
	 * @return origem encontrada, se existir
	 */
	Optional<SalesOrigin> findByName(String name);

	/**
	 * Persiste uma origem (criação ou atualização).
	 *
	 * @param origin dados da origem
	 * @return origem persistida com identificador
	 */
	SalesOrigin save(SalesOrigin origin);

	/**
	 * Remove uma origem pelo identificador.
	 *
	 * @param id identificador da origem
	 */
	void deleteById(UUID id);
}
