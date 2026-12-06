package com.atelie.ecommerce.domain.fiscal.gateway;

import java.util.Optional;

/**
 * Porta de consulta do código IBGE do município a partir do CEP.
 */
public interface CityCodeLookup {

	/**
	 * Busca o código IBGE do município do CEP.
	 *
	 * @param zipCode CEP com 8 dígitos
	 * @return código IBGE de 7 dígitos, ou vazio quando não encontrado
	 */
	Optional<String> findIbgeCodeByZipCode(String zipCode);
}
