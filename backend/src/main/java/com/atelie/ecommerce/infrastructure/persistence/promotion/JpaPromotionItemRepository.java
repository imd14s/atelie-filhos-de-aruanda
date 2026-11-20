package com.atelie.ecommerce.infrastructure.persistence.promotion;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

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
	 * Remove todos os itens de uma promoção.
	 *
	 * @param promotionId
	 *            Id da promoção.
	 */
	void deleteByPromotionId(UUID promotionId);
}
