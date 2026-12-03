package com.atelie.ecommerce.application.service.outdoor;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.atelie.ecommerce.application.dto.outdoor.CreateOutdoorBannerRequest;
import com.atelie.ecommerce.application.dto.outdoor.OutdoorBannerResponse;
import com.atelie.ecommerce.application.dto.outdoor.ReorderOutdoorBannersRequest;
import com.atelie.ecommerce.application.dto.outdoor.UpdateOutdoorBannerRequest;
import com.atelie.ecommerce.domain.catalog.gateway.ProductVariantGateway;
import com.atelie.ecommerce.domain.catalog.model.ProductVariant;
import com.atelie.ecommerce.domain.exception.NotFoundException;
import com.atelie.ecommerce.domain.outdoor.model.OutdoorBanner;
import com.atelie.ecommerce.domain.outdoor.model.OutdoorLinkType;
import com.atelie.ecommerce.domain.outdoor.repository.OutdoorBannerRepository;

/**
 * Regras de negócio do outdoor da loja: curadoria dos banners, resolução do
 * destino do clique, ordenação e validação de variantes/URLs.
 *
 * <p>
 * A vitrine oculta banners cuja variante foi removida ou desativada; o painel
 * mostra todos para que o administrador possa corrigi-los.
 */
@Service
@RequiredArgsConstructor
public class OutdoorBannerService {

	private final OutdoorBannerRepository bannerRepository;
	private final ProductVariantGateway variantGateway;

	/**
	 * Lista os banners que podem ser exibidos na vitrine, na ordem de exibição.
	 *
	 * @return Banners visíveis com o link de clique já resolvido.
	 */
	@Transactional(readOnly = true)
	public List<OutdoorBannerResponse> listForStore() {
		return listBanners(false);
	}

	/**
	 * Lista todos os banners para o painel administrativo, inclusive os que
	 * possuem variante inativa ou removida.
	 *
	 * @return Todos os banners salvos, na ordem de exibição.
	 */
	@Transactional(readOnly = true)
	public List<OutdoorBannerResponse> listForAdmin() {
		return listBanners(true);
	}

	/**
	 * Cadastra um novo banner no fim do carrossel.
	 *
	 * @param request
	 *            Dados do banner informados no painel.
	 * @return Banner criado com seu link resolvido.
	 */
	@Transactional
	public OutdoorBannerResponse create(CreateOutdoorBannerRequest request) {
		int nextPosition = bannerRepository.findAllOrdered().size();
		OutdoorBanner banner = OutdoorBanner.create(request.title(), request.altText(), request.imageDesktopUrl(),
				request.imageMobileUrl(), request.linkType(), request.variantId(), request.customUrl(), nextPosition);
		ProductVariant variant = validateTarget(banner);
		bannerRepository.save(banner);
		return toResponse(banner, variant);
	}

	/**
	 * Edita um banner existente, preservando sua posição no carrossel.
	 *
	 * @param bannerId
	 *            Id do banner a editar.
	 * @param request
	 *            Novos dados do banner.
	 * @return Banner atualizado com seu link resolvido.
	 */
	@Transactional
	public OutdoorBannerResponse update(UUID bannerId, UpdateOutdoorBannerRequest request) {
		OutdoorBanner banner = findById(bannerId);
		banner.setTitle(request.title());
		banner.setAltText(request.altText());
		banner.setImageDesktopUrl(request.imageDesktopUrl());
		banner.setImageMobileUrl(request.imageMobileUrl());
		banner.setLinkType(request.linkType());
		banner.setVariantId(request.variantId());
		banner.setCustomUrl(request.customUrl());
		ProductVariant variant = validateTarget(banner);
		bannerRepository.save(banner);
		return toResponse(banner, variant);
	}

	/**
	 * Exclui um banner e fecha a numeração das posições restantes.
	 *
	 * @param bannerId
	 *            Id do banner a excluir.
	 */
	@Transactional
	public void delete(UUID bannerId) {
		OutdoorBanner banner = findById(bannerId);
		bannerRepository.delete(banner);
		List<OutdoorBanner> remaining = bannerRepository.findAllOrdered();
		for (int index = 0; index < remaining.size(); index++) {
			remaining.get(index).setPosition(index);
		}
		if (!remaining.isEmpty()) {
			bannerRepository.saveAll(remaining);
		}
	}

	/**
	 * Reordena os banners conforme a lista informada. Ids repetidos são
	 * ignorados; qualquer id desconhecido aborta a operação.
	 *
	 * @param request
	 *            Ids dos banners na ordem desejada.
	 * @return Banners reordenados.
	 */
	@Transactional
	public List<OutdoorBannerResponse> reorder(ReorderOutdoorBannersRequest request) {
		List<OutdoorBanner> allBanners = bannerRepository.findAllOrdered();
		Map<UUID, OutdoorBanner> byId = allBanners.stream()
				.collect(Collectors.toMap(OutdoorBanner::getId, Function.identity(), (first, second) -> first));
		Set<UUID> requestedIds = new LinkedHashSet<>(request.bannerIds());
		for (UUID bannerId : requestedIds) {
			if (bannerId == null || !byId.containsKey(bannerId)) {
				throw new NotFoundException("Banner do outdoor não encontrado: " + bannerId);
			}
		}
		List<OutdoorBanner> ordered = new ArrayList<>();
		for (UUID bannerId : requestedIds) {
			OutdoorBanner banner = byId.get(bannerId);
			banner.setPosition(ordered.size());
			ordered.add(banner);
		}
		bannerRepository.saveAll(ordered);
		return ordered.stream().map(banner -> toResponse(banner, resolveVariant(banner))).toList();
	}

	/**
	 * Lista banners aplicando (ou não) o filtro de visibilidade da vitrine e
	 * carregando as variantes relacionadas em uma única consulta.
	 *
	 * @param includeInactive
	 *            Quando verdadeiro, mantém banners com variante inativa/removida.
	 * @return Banners com link resolvido.
	 */
	private List<OutdoorBannerResponse> listBanners(boolean includeInactive) {
		List<OutdoorBanner> banners = bannerRepository.findAllOrdered();
		if (banners.isEmpty()) {
			return List.of();
		}
		List<UUID> variantIds = banners.stream().map(OutdoorBanner::getVariantId).filter(Objects::nonNull)
				.distinct().toList();
		Map<UUID, ProductVariant> variants = variantIds.isEmpty() ? Map.of()
				: variantGateway.findAllByIds(variantIds).stream()
						.collect(Collectors.toMap(ProductVariant::getId, Function.identity(), (first, second) -> first));
		List<OutdoorBannerResponse> responses = new ArrayList<>();
		for (OutdoorBanner banner : banners) {
			ProductVariant variant = banner.getVariantId() == null ? null : variants.get(banner.getVariantId());
			if (!includeInactive && banner.getLinkType() == OutdoorLinkType.VARIANT
					&& (variant == null || !Boolean.TRUE.equals(variant.getActive()))) {
				continue;
			}
			responses.add(toResponse(banner, variant));
		}
		return responses;
	}

	/**
	 * Valida o destino do clique e devolve a variante vinculada, quando houver.
	 *
	 * @param banner
	 *            Banner com os dados já preenchidos.
	 * @return Variante vinculada ou nulo para URLs personalizadas.
	 */
	private ProductVariant validateTarget(OutdoorBanner banner) {
		if (banner.getLinkType() == OutdoorLinkType.VARIANT) {
			if (banner.getVariantId() == null) {
				throw new IllegalArgumentException("Escolha uma variante para o destino do banner");
			}
			ProductVariant variant = variantGateway.findById(banner.getVariantId())
					.orElseThrow(() -> new NotFoundException("Variante não encontrada: " + banner.getVariantId()));
			banner.setCustomUrl(null);
			return variant;
		}
		String customUrl = banner.getCustomUrl();
		if (customUrl == null || customUrl.isBlank()) {
			throw new IllegalArgumentException("Informe a URL de destino do banner");
		}
		String normalizedUrl = customUrl.trim();
		if (!normalizedUrl.startsWith("/") && !normalizedUrl.startsWith("http://")
				&& !normalizedUrl.startsWith("https://")) {
			throw new IllegalArgumentException("A URL deve começar com /, http:// ou https://");
		}
		banner.setCustomUrl(normalizedUrl);
		banner.setVariantId(null);
		return null;
	}

	/**
	 * Busca um banner pelo id ou falha com 404.
	 *
	 * @param bannerId
	 *            Id do banner.
	 * @return Banner encontrado.
	 */
	private OutdoorBanner findById(UUID bannerId) {
		Optional<OutdoorBanner> banner = bannerRepository.findById(bannerId);
		return banner.orElseThrow(() -> new NotFoundException("Banner do outdoor não encontrado: " + bannerId));
	}

	/**
	 * Resolve a variante de um banner para montar a resposta.
	 *
	 * @param banner
	 *            Banner a resolver.
	 * @return Variante encontrada ou nulo.
	 */
	private ProductVariant resolveVariant(OutdoorBanner banner) {
		if (banner.getVariantId() == null) {
			return null;
		}
		return variantGateway.findById(banner.getVariantId()).orElse(null);
	}

	/**
	 * Constrói a resposta pública com a URL de clique e o texto alternativo
	 * resolvidos.
	 *
	 * @param banner
	 *            Banner persistido.
	 * @param variant
	 *            Variante vinculada (pode ser nula).
	 * @return Resposta pronta para a API.
	 */
	private OutdoorBannerResponse toResponse(OutdoorBanner banner, ProductVariant variant) {
		String linkUrl;
		boolean externalLink;
		if (banner.getLinkType() == OutdoorLinkType.VARIANT) {
			String slug = variant == null ? null : variant.getSlug();
			linkUrl = slug == null || slug.isBlank() ? "/produtos" : "/produto/" + slug;
			externalLink = false;
		} else {
			linkUrl = banner.getCustomUrl();
			externalLink = linkUrl != null && (linkUrl.startsWith("http://") || linkUrl.startsWith("https://"));
		}
		String altText = banner.getAltText();
		if (altText == null || altText.isBlank()) {
			altText = variant != null && variant.getTitle() != null ? variant.getTitle() : banner.getTitle();
		}
		return new OutdoorBannerResponse(banner.getId(), banner.getTitle(), altText, banner.getImageDesktopUrl(),
				banner.getImageMobileUrl(), banner.getLinkType().name(), linkUrl, externalLink, banner.getPosition());
	}
}
