package com.atelie.ecommerce.application.service.fiscal;

import java.util.Optional;

import org.springframework.stereotype.Service;

import com.atelie.ecommerce.domain.fiscal.gateway.FiscalSettingsGateway;
import com.atelie.ecommerce.domain.fiscal.model.FiscalProvider;

/**
 * Decide se existe um provedor fiscal ativo para a emissão automática.
 *
 * <p>
 * A loja emite NF-e direto na Sefaz. O provedor só é devolvido quando o admin
 * ligou a emissão automática; com ela desligada, as notas são emitidas
 * manualmente pelo painel.
 * </p>
 */
@Service
public class FiscalProviderFactory {

	private final FiscalSettingsGateway settingsGateway;
	private final SefazFiscalProvider sefazFiscalProvider;

	/**
	 * Cria a fábrica.
	 *
	 * @param settingsGateway     configuração fiscal
	 * @param sefazFiscalProvider provedor Sefaz
	 */
	public FiscalProviderFactory(FiscalSettingsGateway settingsGateway, SefazFiscalProvider sefazFiscalProvider) {
		this.settingsGateway = settingsGateway;
		this.sefazFiscalProvider = sefazFiscalProvider;
	}

	/**
	 * Devolve o provedor da emissão automática, se ligada.
	 *
	 * @return provedor Sefaz, ou vazio quando a emissão automática está desligada
	 */
	public Optional<FiscalProvider> getActiveProvider() {
		boolean automatic = settingsGateway.findCurrent().map(settings -> settings.automaticEmission())
				.orElse(false);
		return automatic ? Optional.of(sefazFiscalProvider) : Optional.empty();
	}
}
