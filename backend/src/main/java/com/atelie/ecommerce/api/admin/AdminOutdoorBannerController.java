package com.atelie.ecommerce.api.admin;

import java.util.List;
import java.util.UUID;

import lombok.RequiredArgsConstructor;

import jakarta.validation.Valid;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.atelie.ecommerce.api.catalog.product.mapper.ProductResponseMapper;
import com.atelie.ecommerce.application.dto.catalog.product.ProductVariantResponse;
import com.atelie.ecommerce.application.dto.outdoor.CreateOutdoorBannerRequest;
import com.atelie.ecommerce.application.dto.outdoor.OutdoorBannerResponse;
import com.atelie.ecommerce.application.dto.outdoor.ReorderOutdoorBannersRequest;
import com.atelie.ecommerce.application.dto.outdoor.UpdateOutdoorBannerRequest;
import com.atelie.ecommerce.application.service.catalog.product.ProductVariantService;
import com.atelie.ecommerce.application.service.outdoor.OutdoorBannerService;
import com.atelie.ecommerce.domain.catalog.model.ProductVariant;

/**
 * Endpoints administrativos da configuração do outdoor: criação, edição,
 * exclusão, reordenação e busca de variantes para o destino dos banners.
 */
@RestController
@RequestMapping("/api/admin/outdoor/banners")
@PreAuthorize("hasRole('ADMIN')")
@RequiredArgsConstructor
public class AdminOutdoorBannerController {

	private final OutdoorBannerService outdoorBannerService;
	private final ProductVariantService productVariantService;
	private final ProductResponseMapper responseMapper;

	/**
	 * Lista todos os banners salvos, inclusive os com variante indisponível.
	 *
	 * @return Banners na ordem de exibição.
	 */
	@GetMapping
	public ResponseEntity<List<OutdoorBannerResponse>> listBanners() {
		return ResponseEntity.ok(outdoorBannerService.listForAdmin());
	}

	/**
	 * Busca variantes do catálogo para a lista de destino do banner.
	 *
	 * @param query
	 *            Termo de busca por título, cor, tamanho ou SKU.
	 * @param pageable
	 *            Paginação da busca.
	 * @return Página de variantes candidatas.
	 */
	@GetMapping("/candidates")
	public ResponseEntity<Page<ProductVariantResponse>> listCandidates(
			@RequestParam(value = "q", required = false) String query, Pageable pageable) {
		Page<ProductVariant> variants = productVariantService.searchAndFilterVariants(query, null, null, pageable);
		return ResponseEntity.ok(variants.map(responseMapper::toVariantResponse));
	}

	/**
	 * Cadastra um novo banner.
	 *
	 * @param request
	 *            Dados do banner.
	 * @return Banner criado.
	 */
	@PostMapping
	public ResponseEntity<OutdoorBannerResponse> createBanner(@Valid @RequestBody CreateOutdoorBannerRequest request) {
		return ResponseEntity.status(HttpStatus.CREATED).body(outdoorBannerService.create(request));
	}

	/**
	 * Edita um banner existente.
	 *
	 * @param bannerId
	 *            Id do banner.
	 * @param request
	 *            Novos dados do banner.
	 * @return Banner atualizado.
	 */
	@PutMapping("/{bannerId}")
	public ResponseEntity<OutdoorBannerResponse> updateBanner(@PathVariable UUID bannerId,
			@Valid @RequestBody UpdateOutdoorBannerRequest request) {
		return ResponseEntity.ok(outdoorBannerService.update(bannerId, request));
	}

	/**
	 * Exclui um banner do outdoor.
	 *
	 * @param bannerId
	 *            Id do banner.
	 * @return Resposta sem conteúdo.
	 */
	@DeleteMapping("/{bannerId}")
	public ResponseEntity<Void> deleteBanner(@PathVariable UUID bannerId) {
		outdoorBannerService.delete(bannerId);
		return ResponseEntity.noContent().build();
	}

	/**
	 * Aplica uma nova ordem aos banners salvos.
	 *
	 * @param request
	 *            Ids dos banners na ordem desejada.
	 * @return Banners reordenados.
	 */
	@PatchMapping("/reorder")
	public ResponseEntity<List<OutdoorBannerResponse>> reorderBanners(
			@Valid @RequestBody ReorderOutdoorBannersRequest request) {
		return ResponseEntity.ok(outdoorBannerService.reorder(request));
	}
}
