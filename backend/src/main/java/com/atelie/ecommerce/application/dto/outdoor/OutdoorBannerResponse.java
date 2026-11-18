package com.atelie.ecommerce.application.dto.outdoor;

import java.util.UUID;

/**
 * Banner do outdoor já preparado para exibição, com o link de clique resolvido.
 *
 * @param id
 *            Identificador do banner.
 * @param title
 *            Título interno do banner.
 * @param altText
 *            Texto alternativo da imagem.
 * @param imageDesktopUrl
 *            URL da arte desktop.
 * @param imageMobileUrl
 *            URL da arte mobile.
 * @param linkType
 *            Tipo de destino (VARIANT ou CUSTOM_URL).
 * @param linkUrl
 *            URL final de clique (ex.: /produto/vela-vermelha).
 * @param externalLink
 *            Indica se o link deve abrir em nova aba.
 * @param position
 *            Posição do banner no carrossel.
 */
public record OutdoorBannerResponse(UUID id, String title, String altText, String imageDesktopUrl, String imageMobileUrl,
		String linkType, String linkUrl, boolean externalLink, int position) {
}
