package com.atelie.ecommerce.infrastructure.persistence.finance;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.atelie.ecommerce.infrastructure.persistence.finance.entity.ProductCostEntity;

/**
 * Repositório JPA do histórico de custo das variantes.
 */
@Repository
public interface JpaProductCostRepository extends JpaRepository<ProductCostEntity, UUID> {

	/**
	 * Histórico das variantes, do mais antigo ao mais novo.
	 *
	 * @param variantIds variantes
	 * @return registros
	 */
	List<ProductCostEntity> findByVariantIdInOrderByValidFromAscCreatedAtAsc(Collection<UUID> variantIds);

	/**
	 * Registro vigente (mais recente) de cada variante informada.
	 *
	 * @param variantIds variantes
	 * @return registros vigentes
	 */
	@Query("""
			SELECT cost FROM ProductCostEntity cost
			WHERE cost.variantId IN :variantIds
			AND NOT EXISTS (
				SELECT newer FROM ProductCostEntity newer
				WHERE newer.variantId = cost.variantId
				AND (newer.validFrom > cost.validFrom
					OR (newer.validFrom = cost.validFrom AND newer.createdAt > cost.createdAt))
			)
			""")
	List<ProductCostEntity> findCurrentByVariantIds(@Param("variantIds") Collection<UUID> variantIds);

	/**
	 * Registros vigentes ligados a uma ficha.
	 *
	 * @param recipeId ficha
	 * @return registros vigentes
	 */
	@Query("""
			SELECT cost FROM ProductCostEntity cost
			WHERE cost.recipeId = :recipeId AND cost.costType = 'PRODUCTION'
			AND NOT EXISTS (
				SELECT newer FROM ProductCostEntity newer
				WHERE newer.variantId = cost.variantId
				AND (newer.validFrom > cost.validFrom
					OR (newer.validFrom = cost.validFrom AND newer.createdAt > cost.createdAt))
			)
			""")
	List<ProductCostEntity> findCurrentByRecipeId(@Param("recipeId") UUID recipeId);

	/**
	 * Variantes ativas (variante e produto) sem nenhum custo cadastrado.
	 *
	 * @return identificadores
	 */
	@Query(value = """
			SELECT variant.id FROM product_variants variant
			JOIN products product ON product.id = variant.product_id
			WHERE COALESCE(variant.active, true) AND COALESCE(product.active, true)
			AND NOT EXISTS (SELECT 1 FROM product_costs cost WHERE cost.variant_id = variant.id)
			ORDER BY variant.title
			""", nativeQuery = true)
	List<UUID> findActiveVariantIdsWithoutCost();
}
