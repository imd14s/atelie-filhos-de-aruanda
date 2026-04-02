package com.atelie.ecommerce.api.catalog.product;

import com.atelie.ecommerce.application.service.ai.AiContentService;
import com.atelie.ecommerce.application.service.catalog.product.ProductService;
import com.atelie.ecommerce.domain.catalog.model.Product;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/products")
@RequiredArgsConstructor
public class ProductAiController {

    private final AiContentService aiService;
    private final ProductService productService;

    @PostMapping("/{id}/ai/generate-description")
    public ResponseEntity<Map<String, String>> generateDescription(@PathVariable UUID id) {
        Product product = productService.findById(id);
        
        String context = "Produto do Ateliê Filhos de Aruanda";
        String description = aiService.generateDescription(product.getName(), context);
        
        return ResponseEntity.ok(Map.of("description", description));
    }

    @PostMapping("/{id}/ai/remove-background")
    public ResponseEntity<Map<String, String>> removeBackground(@PathVariable UUID id) {
        Product product = productService.findById(id);
        
        if (product.getImageUrl() == null) {
            return ResponseEntity.badRequest().body(Map.of("error", "Produto não tem imagem"));
        }

        String newUrl = aiService.removeImageBackground(product.getImageUrl());
        productService.updateImageUrl(id, newUrl);

        return ResponseEntity.ok(Map.of("newImageUrl", newUrl));
    }
}
