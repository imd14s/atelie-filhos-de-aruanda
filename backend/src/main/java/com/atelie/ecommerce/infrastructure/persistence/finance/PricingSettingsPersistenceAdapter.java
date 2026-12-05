package com.atelie.ecommerce.infrastructure.persistence.finance;

import java.util.Optional;
import java.util.UUID;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.atelie.ecommerce.domain.exception.NotFoundException;
import com.atelie.ecommerce.domain.finance.gateway.PricingSettingsGateway;
import com.atelie.ecommerce.domain.finance.model.PricingSettings;
import com.atelie.ecommerce.infrastructure.persistence.finance.entity.PricingSettingsEntity;

/**
 * Adaptador JPA para persistência das configurações de precificação da empresa.
 */
@Component
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class PricingSettingsPersistenceAdapter implements PricingSettingsGateway {

	private final JpaPricingSettingsRepository repository;

	@Override
	public Optional<PricingSettings> findCurrent() {
		return repository.findFirstByOrderByUpdatedAtDesc().map(this::toDomain);
	}

	@Override
	@Transactional
	public PricingSettings save(PricingSettings settings) {
		PricingSettingsEntity entity = settings.id() == null ? new PricingSettingsEntity()
				: repository.findById(settings.id())
						.orElseThrow(() -> new NotFoundException(
								"Configuração de precificação não encontrada."));
		entity.setDefaultMarginPercent(settings.defaultMarginPercent());
		entity.setTaxPercent(settings.taxPercent());
		entity.setSiteCost(settings.siteCost());
		entity.setPaymentFeePercent(settings.paymentFeePercent());
		entity.setLossPercent(settings.lossPercent());
		return toDomain(repository.save(entity));
	}

	@Override
	@Transactional
	public void deleteById(UUID settingsId) {
		repository.deleteById(settingsId);
	}

	/**
	 * Converte a entidade JPA para o modelo de domínio.
	 *
	 * @param entity entidade persistida
	 * @return modelo de domínio das configurações
	 */
	private PricingSettings toDomain(PricingSettingsEntity entity) {
		return new PricingSettings(entity.getSettingsId(), entity.getDefaultMarginPercent(),
				entity.getTaxPercent(), entity.getSiteCost(), entity.getPaymentFeePercent(),
				entity.getLossPercent(), entity.getCreatedAt(), entity.getUpdatedAt());
	}
}
