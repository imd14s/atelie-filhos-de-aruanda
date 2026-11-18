package com.atelie.ecommerce.domain.outdoor.model;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Modelo de domínio de um banner do outdoor da loja. Guarda as duas artes
 * (desktop/mobile), o destino do clique e a posição de exibição.
 */
public class OutdoorBanner {

	private UUID id;
	private String title;
	private String altText;
	private String imageDesktopUrl;
	private String imageMobileUrl;
	private OutdoorLinkType linkType;
	private UUID variantId;
	private String customUrl;
	private Integer position;
	private LocalDateTime createdAt;
	private LocalDateTime updatedAt;

	public UUID getId() {
		return id;
	}

	public void setId(UUID id) {
		this.id = id;
	}

	public String getTitle() {
		return title;
	}

	public void setTitle(String title) {
		this.title = title;
	}

	public String getAltText() {
		return altText;
	}

	public void setAltText(String altText) {
		this.altText = altText;
	}

	public String getImageDesktopUrl() {
		return imageDesktopUrl;
	}

	public void setImageDesktopUrl(String imageDesktopUrl) {
		this.imageDesktopUrl = imageDesktopUrl;
	}

	public String getImageMobileUrl() {
		return imageMobileUrl;
	}

	public void setImageMobileUrl(String imageMobileUrl) {
		this.imageMobileUrl = imageMobileUrl;
	}

	public OutdoorLinkType getLinkType() {
		return linkType;
	}

	public void setLinkType(OutdoorLinkType linkType) {
		this.linkType = linkType;
	}

	public UUID getVariantId() {
		return variantId;
	}

	public void setVariantId(UUID variantId) {
		this.variantId = variantId;
	}

	public String getCustomUrl() {
		return customUrl;
	}

	public void setCustomUrl(String customUrl) {
		this.customUrl = customUrl;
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
	 * Cria um banner do outdoor com os dados informados pelo administrador.
	 *
	 * @param title
	 *            Título interno do banner.
	 * @param altText
	 *            Texto alternativo da imagem (pode ser nulo).
	 * @param imageDesktopUrl
	 *            URL da arte desktop.
	 * @param imageMobileUrl
	 *            URL da arte mobile.
	 * @param linkType
	 *            Tipo de destino do clique.
	 * @param variantId
	 *            Variante vinculada, quando o destino é uma variante.
	 * @param customUrl
	 *            URL personalizada, quando o destino é uma URL.
	 * @param position
	 *            Posição do banner no carrossel.
	 * @return Banner de domínio recém-criado.
	 */
	public static OutdoorBanner create(String title, String altText, String imageDesktopUrl, String imageMobileUrl,
			OutdoorLinkType linkType, UUID variantId, String customUrl, int position) {
		OutdoorBanner banner = new OutdoorBanner();
		LocalDateTime currentTime = LocalDateTime.now();
		banner.setId(UUID.randomUUID());
		banner.setTitle(title);
		banner.setAltText(altText);
		banner.setImageDesktopUrl(imageDesktopUrl);
		banner.setImageMobileUrl(imageMobileUrl);
		banner.setLinkType(linkType);
		banner.setVariantId(variantId);
		banner.setCustomUrl(customUrl);
		banner.setPosition(position);
		banner.setCreatedAt(currentTime);
		banner.setUpdatedAt(currentTime);
		return banner;
	}
}
