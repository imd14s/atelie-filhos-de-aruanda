package com.atelie.ecommerce.api.catalog.home;

import java.util.List;

import lombok.RequiredArgsConstructor;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.atelie.ecommerce.application.dto.catalog.home.HomeHighlightResponse;
import com.atelie.ecommerce.application.service.catalog.home.HomeHighlightService;

/**
 * Controller público dos destaques da Home. Alimenta o carrossel "Destaques do
 * Ateliê" da página inicial da loja.
 */
@RestController
@RequestMapping("/api/home")
@RequiredArgsConstructor
public class HomeHighlightController {

	private final HomeHighlightService homeHighlightService;

	/**
	 * Lista os destaques da Home na ordem de exibição do carrossel. Variantes
	 * inativas não são retornadas para a vitrine.
	 *
	 * @return Lista de destaques ordenados.
	 */
	@GetMapping("/highlights")
	public ResponseEntity<List<HomeHighlightResponse>> listHighlights() {
		return ResponseEntity.ok(homeHighlightService.listHighlights(false));
	}
}
