package com.atelie.ecommerce.infrastructure.persistence.promotion;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/**
 * Repositório Spring Data dos itens das promoções.
 */
public interface JpaPromotionItemRepository extends JpaRepository<PromotionItemEntity, UUID> {

	/**
	 * Lista os itens de uma promoção na ordem do carrossel.
	 *
	 * @param promotionId
	 *            Id da promoção.
	 * @return Itens ordenados pela posição.
	 */
	List<PromotionItemEntity> findByPromotionIdOrderByPositionAsc(UUID promotionId);

	/**
	 * Remove todos os itens de uma promoção com um DELETE em lote.
	 *
	 * <p>A exclusão precisa ser executada no banco antes dos INSERTs da nova
	 * seleção: uma exclusão derivada do Spring Data apenas marca as entidades
	 * para remoção, e o Hibernate grava os inserts primeiro, esbarrando na
	 * chave única (promotion_id, variant_id) quando a variante é mantida.
	 *
	 * @param promotionId
	 *            Id da promoção.
	 */
	@Modifying(flushAutomatically = true, clearAutomatically = true)
	@Query("delete from PromotionItemEntity item where item.promotionId = :promotionId")
	void deleteByPromotionId(@Param("promotionId") UUID promotionId);
}
