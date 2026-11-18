package com.atelie.ecommerce.application.dto.outdoor;

import java.util.UUID;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import com.atelie.ecommerce.domain.outdoor.model.OutdoorLinkType;

/**
 * Dados para editar um banner do outdoor. A posição não é alterada aqui: use a
 * reordenação dedicada.
 *
 * @param title
 *            Título interno do banner.
 * @param altText
 *            Texto alternativo da imagem (opcional).
 * @param imageDesktopUrl
 *            URL da arte desktop (1920x600).
 * @param imageMobileUrl
 *            URL da arte mobile (800x600).
 * @param linkType
 *            Tipo de destino do clique.
 * @param variantId
 *            Id da variante quando linkType for VARIANT.
 * @param customUrl
 *            URL interna (começa com /) ou externa (http/https).
 */
public record UpdateOutdoorBannerRequest(
		@NotBlank(message = "Informe o título do banner") @Size(max = 255) String title,
		@Size(max = 255) String altText,
		@NotBlank(message = "Envie a imagem para desktop") @Size(max = 512) String imageDesktopUrl,
		@NotBlank(message = "Envie a imagem para mobile") @Size(max = 512) String imageMobileUrl,
		@NotNull(message = "Escolha o destino do clique") OutdoorLinkType linkType, UUID variantId,
		@Pattern(regexp = "^(/|https?://).+", message = "Informe uma URL iniciando com /, http:// ou https://") @Size(max = 2048) String customUrl) {
}
