package com.atelie.ecommerce.domain.finance.gateway;

import java.util.Optional;

import com.atelie.ecommerce.domain.finance.model.FinanceSettings;

/**
 * Porta de persistência dos parâmetros financeiros globais.
 */
public interface FinanceSettingsGateway {

	/**
	 * Lê a configuração financeira (linha única).
	 *
	 * @return configuração existente, se houver
	 */
	Optional<FinanceSettings> find();

	/**
	 * Persiste a configuração financeira.
	 *
	 * @param settings valores a salvar
	 * @return configuração persistida
	 */
	FinanceSettings save(FinanceSettings settings);
}
