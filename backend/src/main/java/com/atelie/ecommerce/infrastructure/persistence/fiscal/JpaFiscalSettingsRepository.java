package com.atelie.ecommerce.infrastructure.persistence.fiscal;

import java.util.Optional;
import java.util.UUID;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import com.atelie.ecommerce.infrastructure.persistence.fiscal.entity.FiscalSettingsEntity;

/**
 * Repositório JPA da configuração de emissão de NF-e.
 */
public interface JpaFiscalSettingsRepository extends JpaRepository<FiscalSettingsEntity, UUID> {

	/**
	 * Busca a configuração mais recente.
	 *
	 * @return configuração vigente
	 */
	Optional<FiscalSettingsEntity> findFirstByOrderByUpdatedAtDesc();

	/**
	 * Busca a configuração vigente bloqueando a linha para reservar numeração.
	 *
	 * @return configuração bloqueada para escrita
	 */
	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("SELECT settings FROM FiscalSettingsEntity settings ORDER BY settings.createdAt ASC LIMIT 1")
	Optional<FiscalSettingsEntity> findCurrentForUpdate();
}
