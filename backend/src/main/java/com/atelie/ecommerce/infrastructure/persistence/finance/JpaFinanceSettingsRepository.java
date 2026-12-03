package com.atelie.ecommerce.infrastructure.persistence.finance;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.atelie.ecommerce.infrastructure.persistence.finance.entity.FinanceSettingsEntity;

/**
 * Repositório JPA dos parâmetros financeiros globais.
 */
@Repository
public interface JpaFinanceSettingsRepository extends JpaRepository<FinanceSettingsEntity, UUID> {

	/**
	 * Lê a configuração mais recente.
	 *
	 * @return configuração existente, se houver
	 */
	Optional<FinanceSettingsEntity> findFirstByOrderByUpdatedAtDesc();
}
