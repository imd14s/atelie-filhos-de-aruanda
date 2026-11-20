package com.atelie.ecommerce.api.promotion;

import java.util.List;

import lombok.RequiredArgsConstructor;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.atelie.ecommerce.application.dto.promotion.PromotionResponse;
import com.atelie.ecommerce.application.service.promotion.PromotionService;

/**
 * Controller público das promoções da loja. Alimenta os carrosséis da Home e as
 * páginas individuais de cada promoção. Promoções vazias não são expostas.
 */
@RestController
@RequestMapping("/api/home")
@RequiredArgsConstructor
public class PublicPromotionController {

	private final PromotionService promotionService;

	/**
	 * Lista as promoções na ordem dos carrosséis da Home.
	 *
	 * @return Promoções com ao menos uma variante ativa, na ordem de exibição.
	 */
	@GetMapping("/promotions")
	public ResponseEntity<List<PromotionResponse>> listPromotions() {
		return ResponseEntity.ok(promotionService.listPromotions(false));
	}

	/**
	 * Abre a página pública de uma promoção pelo slug.
	 *
	 * @param slug
	 *            Slug único da promoção.
	 * @return Promoção com suas variantes ativas ordenadas.
	 */
	@GetMapping("/promotions/{slug}")
	public ResponseEntity<PromotionResponse> getPromotionBySlug(@PathVariable String slug) {
		return ResponseEntity.ok(promotionService.getBySlugForStore(slug));
	}
}
