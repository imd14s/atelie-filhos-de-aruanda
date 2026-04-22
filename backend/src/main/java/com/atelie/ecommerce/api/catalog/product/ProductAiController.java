package com.atelie.ecommerce.api.catalog.product;

import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import com.atelie.ecommerce.application.dto.catalog.product.AiBackgroundRemovalResponse;
import com.atelie.ecommerce.application.dto.catalog.product.AiDescriptionResponse;
import com.atelie.ecommerce.application.service.ai.AiContentService;
import com.atelie.ecommerce.application.service.catalog.product.ProductService;
import com.atelie.ecommerce.domain.catalog.model.Product;
import com.atelie.ecommerce.domain.exception.BusinessException;



/**
 * Controller para funcionalidades de IA aplicadas a produtos.
 * Alinhado com a Fase 3 da Auditoria: Expurgo de Map<String, Object>.
 */
@RestController
@RequestMapping("/api/products")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class ProductAiController {

    private final AiContentService aiService;
    private final ProductService productService;

    @PostMapping("/{id}/ai-descriptions")
    public ResponseEntity<AiDescriptionResponse> generateDescription(@PathVariable UUID entityId) {
        Product product = productService.findById(id);
        
        String context = "Produto do Ateliê Filhos de Aruanda";
        String description = aiService.generateDescription(product.getName(), context);
        
        return ResponseEntity.ok(new AiDescriptionResponse(description));
    }

    @PostMapping("/{id}/ai-background-removals")
    public ResponseEntity<AiBackgroundRemovalResponse> removeBackground(@PathVariable UUID entityId) {
        Product product = productService.findById(id);
        
        if (product.getImageUrl() == null || product.getImageUrl().isBlank()) {
            throw new BusinessException("Produto não possui imagem para processamento.");
        }

        String newUrl = aiService.removeImageBackground(product.getImageUrl());
        productService.updateImageUrl(id, newUrl);

        return ResponseEntity.ok(new AiBackgroundRemovalResponse(newUrl));
    }
}
