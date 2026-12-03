package com.atelie.ecommerce.infrastructure.persistence.finance;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.atelie.ecommerce.infrastructure.persistence.finance.entity.SupplyEntity;

/**
 * Repositório Spring Data JPA para insumos de produção.
 */
public interface JpaSupplyRepository extends JpaRepository<SupplyEntity, UUID> {

	/**
	 * Lista todos os insumos ordenados alfabeticamente.
	 *
	 * @return lista de insumos
	 */
	List<SupplyEntity> findAllByOrderByNameAsc();

	/**
	 * Busca um insumo pelo nome exato ignorando maiúsculas e minúsculas.
	 *
	 * @param name nome do insumo
	 * @return insumo encontrado ou vazio
	 */
	Optional<SupplyEntity> findByNameIgnoreCase(String name);

	/**
	 * Verifica se o insumo está sendo usado em alguma ficha técnica.
	 *
	 * @param supplyId identificador do insumo
	 * @return verdadeiro quando existe ao menos um vínculo
	 */
	@Query("SELECT CASE WHEN COUNT(item) > 0 THEN true ELSE false END "
			+ "FROM PricingRecipeItemEntity item WHERE item.supply.supplyId = :supplyId")
	boolean isUsedInAnyRecipe(@Param("supplyId") UUID supplyId);
}
