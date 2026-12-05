package com.atelie.ecommerce.infrastructure.persistence.finance;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.atelie.ecommerce.infrastructure.persistence.finance.entity.SalesChannelEntity;

/**
 * Repositório JPA dos canais de venda.
 */
public interface JpaSalesChannelRepository extends JpaRepository<SalesChannelEntity, UUID> {

	/**
	 * Lista todos os canais em ordem alfabética.
	 *
	 * @return canais cadastrados
	 */
	List<SalesChannelEntity> findAllByOrderByNameAsc();

	/**
	 * Lista apenas os canais ativos em ordem alfabética.
	 *
	 * @return canais ativos
	 */
	List<SalesChannelEntity> findAllByActiveTrueOrderByNameAsc();

	/**
	 * Busca um canal pelo nome ignorando maiúsculas e minúsculas.
	 *
	 * @param name nome do canal
	 * @return canal encontrado ou vazio
	 */
	Optional<SalesChannelEntity> findByNameIgnoreCase(String name);
}
