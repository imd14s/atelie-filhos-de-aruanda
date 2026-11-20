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
import com.atelie.ecommerce.application.dto.promotion.CreatePromotionRequest;
import com.atelie.ecommerce.application.dto.promotion.PromotionResponse;
import com.atelie.ecommerce.application.dto.promotion.ReorderPromotionsRequest;
import com.atelie.ecommerce.application.dto.promotion.ReplacePromotionItemsRequest;
import com.atelie.ecommerce.application.dto.promotion.UpdatePromotionRequest;
import com.atelie.ecommerce.application.service.catalog.product.ProductVariantService;
import com.atelie.ecommerce.application.service.promotion.PromotionService;
import com.atelie.ecommerce.domain.catalog.model.ProductVariant;

/**
 * Endpoints administrativos das promoções: criação, renomeação, exclusão,
 * reordenação dos carrosséis, curadoria das variantes e busca de candidatas.
 */
@RestController
@RequestMapping("/api/admin/promotions")
@PreAuthorize("hasRole('ADMIN')")
@RequiredArgsConstructor
public class AdminPromotionController {

	private final PromotionService promotionService;
	private final ProductVariantService productVariantService;
	private final ProductResponseMapper responseMapper;

	/**
	 * Lista todas as promoções para o painel, inclusive as vazias.
	 *
	 * @return Promoções na ordem de exibição da Home.
	 */
	@GetMapping
	public ResponseEntity<List<PromotionResponse>> listPromotions() {
		return ResponseEntity.ok(promotionService.listPromotions(true));
	}

	/**
	 * Cria uma nova promoção com o nome informado.
	 *
	 * @param request
	 *            Nome da promoção.
	 * @return Promoção criada (201).
	 */
	@PostMapping
	public ResponseEntity<PromotionResponse> createPromotion(@Valid @RequestBody CreatePromotionRequest request) {
		return ResponseEntity.status(HttpStatus.CREATED).body(promotionService.create(request));
	}

	/**
	 * Renomeia uma promoção mantendo o slug público.
	 *
	 * @param promotionId
	 *            Id da promoção.
	 * @param request
	 *            Novo nome da promoção.
	 * @return Promoção atualizada.
	 */
	@PutMapping("/{promotionId}")
	public ResponseEntity<PromotionResponse> renamePromotion(@PathVariable UUID promotionId,
			@Valid @RequestBody UpdatePromotionRequest request) {
		return ResponseEntity.ok(promotionService.rename(promotionId, request));
	}

	/**
	 * Exclui uma promoção e todos os seus itens.
	 *
	 * @param promotionId
	 *            Id da promoção.
	 * @return Resposta sem conteúdo (204).
	 */
	@DeleteMapping("/{promotionId}")
	public ResponseEntity<Void> deletePromotion(@PathVariable UUID promotionId) {
		promotionService.delete(promotionId);
		return ResponseEntity.noContent().build();
	}

	/**
	 * Aplica uma nova ordem aos carrosséis da Home.
	 *
	 * @param request
	 *            Ids das promoções na ordem desejada.
	 * @return Promoções reordenadas.
	 */
	@PatchMapping("/reorder")
	public ResponseEntity<List<PromotionResponse>> reorderPromotions(
			@Valid @RequestBody ReorderPromotionsRequest request) {
		return ResponseEntity.ok(promotionService.reorder(request));
	}

	/**
	 * Substitui as variantes de uma promoção pela ordem informada.
	 *
	 * @param promotionId
	 *            Id da promoção.
	 * @param request
	 *            Ids das variantes na ordem do carrossel.
	 * @return Promoção com a nova seleção.
	 */
	@PutMapping("/{promotionId}/items")
	public ResponseEntity<PromotionResponse> replaceItems(@PathVariable UUID promotionId,
			@Valid @RequestBody ReplacePromotionItemsRequest request) {
		return ResponseEntity.ok(promotionService.replaceItems(promotionId, request.variantIds()));
	}

	/**
	 * Busca variantes do catálogo para a curadoria da promoção.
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
}
