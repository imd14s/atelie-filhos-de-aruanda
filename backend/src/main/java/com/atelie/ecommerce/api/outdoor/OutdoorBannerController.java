package com.atelie.ecommerce.api.outdoor;

import java.util.List;

import lombok.RequiredArgsConstructor;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.atelie.ecommerce.application.dto.outdoor.OutdoorBannerResponse;
import com.atelie.ecommerce.application.service.outdoor.OutdoorBannerService;

/**
 * Controller público do outdoor da loja. Alimenta o carrossel exibido acima do
 * hero da página inicial. Sem banners salvos, devolve uma lista vazia.
 */
@RestController
@RequestMapping("/api/home")
@RequiredArgsConstructor
public class OutdoorBannerController {

	private final OutdoorBannerService outdoorBannerService;

	/**
	 * Lista os banners visíveis na vitrine, na ordem de exibição.
	 *
	 * @return Banners do outdoor com o link de clique resolvido.
	 */
	@GetMapping("/outdoor")
	public ResponseEntity<List<OutdoorBannerResponse>> listOutdoorBanners() {
		return ResponseEntity.ok(outdoorBannerService.listForStore());
	}
}
