package com.atelie.ecommerce.domain.finance.gateway;

import java.util.Optional;
import java.util.UUID;

import com.atelie.ecommerce.domain.finance.model.PricingSettings;

/**
 * Porta de acesso às configurações de precificação da empresa.
 */
public interface PricingSettingsGateway {

	/**
	 * Busca a configuração de precificação vigente.
	 *
	 * @return configuração existente ou vazio quando ainda não configurada
	 */
	Optional<PricingSettings> findCurrent();

	/**
	 * Grava a configuração de precificação.
	 *
	 * @param settings configuração a persistir
	 * @return configuração persistida
	 */
	PricingSettings save(PricingSettings settings);

	/**
	 * Remove todas as configurações existentes (uso restrito a testes).
	 *
	 * @param settingsId identificador da configuração removida
	 */
	void deleteById(UUID settingsId);
}
