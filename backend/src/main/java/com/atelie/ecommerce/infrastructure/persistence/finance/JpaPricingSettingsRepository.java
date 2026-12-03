package com.atelie.ecommerce.infrastructure.persistence.finance;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.atelie.ecommerce.infrastructure.persistence.finance.entity.PricingSettingsEntity;

/**
 * Repositório JPA das configurações de precificação da empresa.
 */
public interface JpaPricingSettingsRepository extends JpaRepository<PricingSettingsEntity, UUID> {

	/**
	 * Busca a configuração de precificação vigente.
	 *
	 * @return configuração mais recente ou vazio
	 */
	Optional<PricingSettingsEntity> findFirstByOrderByUpdatedAtDesc();
}
