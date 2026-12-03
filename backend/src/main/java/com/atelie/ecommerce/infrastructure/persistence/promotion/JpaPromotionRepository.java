package com.atelie.ecommerce.infrastructure.persistence.promotion;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Repositório Spring Data das promoções da Home.
 */
public interface JpaPromotionRepository extends JpaRepository<PromotionEntity, UUID> {

	/**
	 * Lista as promoções na ordem de exibição dos carrosséis.
	 *
	 * @return Promoções ordenadas pela posição.
	 */
	List<PromotionEntity> findAllByOrderByPositionAsc();

	/**
	 * Busca uma promoção pelo slug público.
	 *
	 * @param slug
	 *            Slug da promoção.
	 * @return Promoção encontrada ou vazio.
	 */
	Optional<PromotionEntity> findBySlug(String slug);
}
