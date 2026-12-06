package com.atelie.ecommerce.domain.company.gateway;

import java.util.Optional;

import com.atelie.ecommerce.domain.company.model.CompanyProfile;

/**
 * Porta de persistência do cadastro único da empresa.
 */
public interface CompanyProfileGateway {

	/**
	 * Busca o cadastro atual.
	 *
	 * @return cadastro, se existir
	 */
	Optional<CompanyProfile> findCurrent();

	/**
	 * Grava o cadastro (linha única).
	 *
	 * @param profile cadastro
	 * @return cadastro gravado
	 */
	CompanyProfile save(CompanyProfile profile);
}
