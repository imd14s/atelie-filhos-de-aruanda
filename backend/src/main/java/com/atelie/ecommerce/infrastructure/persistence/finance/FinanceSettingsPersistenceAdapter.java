package com.atelie.ecommerce.infrastructure.persistence.finance;

import java.util.Optional;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.atelie.ecommerce.domain.finance.gateway.FinanceSettingsGateway;
import com.atelie.ecommerce.domain.finance.model.FinanceSettings;
import com.atelie.ecommerce.infrastructure.persistence.finance.entity.FinanceSettingsEntity;

/**
 * Adaptador JPA dos parâmetros financeiros globais.
 */
@Component
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class FinanceSettingsPersistenceAdapter implements FinanceSettingsGateway {

	private final JpaFinanceSettingsRepository repository;

	@Override
	public Optional<FinanceSettings> find() {
		return repository.findFirstByOrderByUpdatedAtDesc().map(this::toDomain);
	}

	@Override
	@Transactional
	public FinanceSettings save(FinanceSettings settings) {
		FinanceSettingsEntity entity = repository.findFirstByOrderByUpdatedAtDesc().orElseGet(FinanceSettingsEntity::new);
		entity.setSiteMarginPercent(settings.siteMarginPercent());
		return toDomain(repository.save(entity));
	}

	/**
	 * Converte a entidade JPA para o modelo de domínio.
	 *
	 * @param entity entidade persistida
	 * @return configuração de domínio
	 */
	private FinanceSettings toDomain(FinanceSettingsEntity entity) {
		return new FinanceSettings(entity.getSiteMarginPercent());
	}
}
