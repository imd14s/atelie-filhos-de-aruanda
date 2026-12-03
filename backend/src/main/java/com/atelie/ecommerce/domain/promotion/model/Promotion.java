package com.atelie.ecommerce.domain.promotion.model;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Modelo de domínio de uma promoção curada pelo administrador. Cada promoção
 * corresponde a um carrossel na Home e a uma página pública com as variantes
 * escolhidas.
 *
 * <p>O slug é a chave pública estável da página: ao renomear a promoção, o slug
 * permanece o mesmo para não quebrar links já divulgados.
 */
public class Promotion {

	private UUID id;
	private String name;
	private String slug;
	private Integer position;
	private LocalDateTime createdAt;
	private LocalDateTime updatedAt;

	public UUID getId() {
		return id;
	}

	public void setId(UUID id) {
		this.id = id;
	}

	public String getName() {
		return name;
	}

	public void setName(String name) {
		this.name = name;
	}

	public String getSlug() {
		return slug;
	}

	public void setSlug(String slug) {
		this.slug = slug;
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

	public LocalDateTime getUpdatedAt() {
		return updatedAt;
	}

	public void setUpdatedAt(LocalDateTime updatedAt) {
		this.updatedAt = updatedAt;
	}

	/**
	 * Cria uma promoção com nome, slug público e posição no carrossel.
	 *
	 * @param name
	 *            Nome exibido como título do carrossel na loja.
	 * @param slug
	 *            Slug único usado na URL pública da promoção.
	 * @param position
	 *            Posição da promoção na Home (0 = primeiro carrossel).
	 * @return Promoção de domínio recém-criada.
	 */
	public static Promotion create(String name, String slug, int position) {
		Promotion promotion = new Promotion();
		LocalDateTime currentTime = LocalDateTime.now();
		promotion.setId(UUID.randomUUID());
		promotion.setName(name);
		promotion.setSlug(slug);
		promotion.setPosition(position);
		promotion.setCreatedAt(currentTime);
		promotion.setUpdatedAt(currentTime);
		return promotion;
	}
}
