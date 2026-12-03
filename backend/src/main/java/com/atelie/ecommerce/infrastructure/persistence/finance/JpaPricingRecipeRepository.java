package com.atelie.ecommerce.infrastructure.persistence.finance;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.atelie.ecommerce.infrastructure.persistence.finance.entity.PricingRecipeEntity;

/**
 * Repositório Spring Data JPA para fichas de precificação.
 */
public interface JpaPricingRecipeRepository extends JpaRepository<PricingRecipeEntity, UUID> {

	/**
	 * Lista todas as fichas ordenadas alfabeticamente pelo nome.
	 *
	 * @return lista de fichas
	 */
	List<PricingRecipeEntity> findAllByOrderByNameAsc();
}
