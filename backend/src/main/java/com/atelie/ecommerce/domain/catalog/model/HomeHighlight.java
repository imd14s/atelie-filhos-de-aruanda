package com.atelie.ecommerce.domain.catalog.model;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Modelo de dominio que representa uma variante de produto marcada como
 * destaque da Home (carrossel "Destaques do Ateliê").
 *
 * <p>A posicao define a ordem de exibicao no carrossel da loja: posicao 0 e o
 * primeiro item, e assim por diante.
 */
public class HomeHighlight {

	private UUID id;
	private UUID variantId;
	private Integer position;
	private LocalDateTime createdAt;

	public HomeHighlight() {
	}

	public UUID getId() {
		return id;
	}

	public void setId(UUID id) {
		this.id = id;
	}

	public UUID getVariantId() {
		return variantId;
	}

	public void setVariantId(UUID variantId) {
		this.variantId = variantId;
	}

	public Integer getPosition() {
		return position;
	}

	public void setPosition(Integer position) {
		this.position = position;
	}

	public LocalDateTime getCreatedAt() {
		return createdAt;
	}

	public void setCreatedAt(LocalDateTime createdAt) {
		this.createdAt = createdAt;
	}

	/**
	 * Cria um destaque para a variante informada na posicao informada.
	 *
	 * @param variantId
	 *            Identificador da variante destacada.
	 * @param position
	 *            Posicao do destaque na ordem de exibicao do carrossel.
	 * @return Modelo de dominio do destaque.
	 */
	public static HomeHighlight create(UUID variantId, int position) {
		HomeHighlight highlight = new HomeHighlight();
		highlight.setId(UUID.randomUUID());
		highlight.setVariantId(variantId);
		highlight.setPosition(position);
		highlight.setCreatedAt(LocalDateTime.now());
		return highlight;
	}
}
