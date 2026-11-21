package com.atelie.ecommerce.domain.promotion.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.atelie.ecommerce.domain.promotion.model.Promotion;
import com.atelie.ecommerce.domain.promotion.model.PromotionItem;

/**
 * Porta de persistência das promoções e de seus itens. A camada de aplicação
 * depende apenas desta interface, sem conhecer JPA.
 */
public interface PromotionRepository {

	/**
	 * Lista todas as promoções na ordem de exibição da Home.
	 *
	 * @return Promoções em ordem crescente de posição.
	 */
	List<Promotion> findAllOrdered();

	/**
	 * Busca uma promoção pelo identificador interno.
	 *
	 * @param promotionId
	 *            Id da promoção.
	 * @return Promoção encontrada ou vazio.
	 */
	Optional<Promotion> findById(UUID promotionId);

	/**
	 * Busca uma promoção pelo slug público.
	 *
	 * @param slug
	 *            Slug da promoção.
	 * @return Promoção encontrada ou vazio.
	 */
	Optional<Promotion> findBySlug(String slug);

	/**
	 * Grava uma promoção (criação ou edição).
	 *
	 * @param promotion
	 *            Promoção a gravar.
	 * @return Promoção persistida.
	 */
	Promotion save(Promotion promotion);

	/**
	 * Grava a lista completa de promoções já numerada.
	 *
	 * @param promotions
	 *            Promoções na ordem desejada.
	 */
	void saveAll(List<Promotion> promotions);

	/**
	 * Remove uma promoção e, por cascata, seus itens.
	 *
	 * @param promotion
	 *            Promoção a remover.
	 */
	void delete(Promotion promotion);

	/**
	 * Lista os itens de uma promoção na ordem do carrossel.
	 *
	 * @param promotionId
	 *            Id da promoção.
	 * @return Itens ordenados pela posição.
	 */
	List<PromotionItem> findItemsByPromotionId(UUID promotionId);

	/**
	 * Remove todos os itens de uma promoção antes de regravar a seleção.
	 *
	 * @param promotionId
	 *            Id da promoção.
	 */
	void deleteItemsByPromotionId(UUID promotionId);

	/**
	 * Grava os itens de uma promoção na ordem informada.
	 *
	 * @param items
	 *            Itens já numerados.
	 */
	void saveItems(List<PromotionItem> items);
}
