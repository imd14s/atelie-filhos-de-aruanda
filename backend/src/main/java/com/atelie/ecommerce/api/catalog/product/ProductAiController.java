package com.atelie.ecommerce.api.catalog.product;

import java.util.UUID;

import lombok.RequiredArgsConstructor;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import com.atelie.ecommerce.application.dto.catalog.product.AiBackgroundRemovalResponse;
import com.atelie.ecommerce.application.dto.catalog.product.AiDescriptionResponse;
import com.atelie.ecommerce.application.dto.catalog.product.AiGenerateContentRequest;
import com.atelie.ecommerce.application.dto.catalog.product.AiGeneratedContentResponse;
import com.atelie.ecommerce.application.service.ai.AiContentService;
import com.atelie.ecommerce.application.service.ai.VertexProductContentService;
import com.atelie.ecommerce.application.service.catalog.product.ProductService;
import com.atelie.ecommerce.application.service.company.BrandIdentityService;
import com.atelie.ecommerce.domain.catalog.model.Product;
import com.atelie.ecommerce.domain.exception.BusinessException;

/**
 * Controller para funcionalidades de IA aplicadas a produtos. Alinhado com a
 * Fase 3 da Auditoria: Expurgo de Map<String, Object>.
 */
@RestController
@RequestMapping("/api/products")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class ProductAiController {

	private final AiContentService aiService;
	private final ProductService productService;
	private final VertexProductContentService vertexProductContentService;
	private final BrandIdentityService brandIdentityService;

	/**
	 * Gera/melhora título e descrição via Vertex AI a partir da imagem de capa (base64),
	 * título e descrição atuais. Não exige produto salvo (não usa id). Preserva as imagens
	 * da descrição e respeita o template configurado em Configurações → IA.
	 */
	@PostMapping("/ai/generate-content")
	public ResponseEntity<AiGeneratedContentResponse> generateContent(@RequestBody AiGenerateContentRequest request) {
		VertexProductContentService.GeneratedContent generated = vertexProductContentService.generate(request.title(),
				request.description(), request.imageBase64(), request.imageMimeType(), request.instrucaoExtra());
		return ResponseEntity.ok(new AiGeneratedContentResponse(generated.title(), generated.description()));
	}

	@PostMapping("/{id}/ai-descriptions")
	public ResponseEntity<AiDescriptionResponse> generateDescription(@PathVariable UUID id) {
		Product product = productService.findById(id);

		String context = "Produto do " + brandIdentityService.current().storeName();
		String description = aiService.generateDescription(product.getTitle(), context);

		return ResponseEntity.ok(new AiDescriptionResponse(description));
	}

	@PostMapping("/{id}/ai-background-removals")
	public ResponseEntity<AiBackgroundRemovalResponse> removeBackground(@PathVariable UUID id) {
		Product product = productService.findById(id);

		if (product.getImageUrl() == null || product.getImageUrl().isBlank()) {
			throw new BusinessException("Produto não possui imagem para processamento.");
		}

		String newUrl = aiService.removeImageBackground(product.getImageUrl());
		productService.updateImageUrl(id, newUrl);

		return ResponseEntity.ok(new AiBackgroundRemovalResponse(newUrl));
	}
}
