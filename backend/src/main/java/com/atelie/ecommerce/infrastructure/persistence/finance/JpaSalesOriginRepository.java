package com.atelie.ecommerce.infrastructure.persistence.finance;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.atelie.ecommerce.infrastructure.persistence.finance.entity.SalesOriginEntity;

/**
 * Repositório JPA das origens de venda/despesa.
 */
@Repository
public interface JpaSalesOriginRepository extends JpaRepository<SalesOriginEntity, UUID> {

	/**
	 * Busca uma origem pelo nome, ignorando maiúsculas/minúsculas.
	 *
	 * @param name nome procurado
	 * @return origem encontrada, se existir
	 */
	Optional<SalesOriginEntity> findByNameIgnoreCase(String name);

	/**
	 * Verifica se já existe origem com o nome informado.
	 *
	 * @param name nome procurado
	 * @return verdadeiro quando o nome já está em uso
	 */
	boolean existsByNameIgnoreCase(String name);
}
