package com.atelie.ecommerce.domain.catalog.repository;

import java.util.List;
import java.util.UUID;

import com.atelie.ecommerce.domain.catalog.model.HomeHighlight;

/**
 * Porta (Port) de persistencia dos destaques da Home. Define o contrato que a
 * camada de aplicacao usa para ler e gravar a ordem de exibicao do carrossel
 * "Destaques do Ateliê".
 */
public interface HomeHighlightRepository {

	/**
	 * Lista todos os destaques ordenados pela posicao de exibicao.
	 *
	 * @return Lista de destaques em ordem crescente de posicao.
	 */
	List<HomeHighlight> findAllOrdered();

	/**
	 * Remove todos os destaques registrados.
	 */
	void deleteAll();

	/**
	 * Grava a lista completa de destaques na ordem informada.
	 *
	 * @param highlights
	 *            Destaques a persistir, ja na ordem de exibicao desejada.
	 */
	void saveAll(List<HomeHighlight> highlights);

	/**
	 * Busca os ids das variantes que estao marcadas como destaque.
	 *
	 * @return Conjunto de ids de variantes destacadas.
	 */
	default List<UUID> findHighlightedVariantIds() {
		return findAllOrdered().stream().map(HomeHighlight::getVariantId).toList();
	}
}
