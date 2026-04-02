package com.atelie.ecommerce.api.catalog.product.image;

import com.atelie.ecommerce.application.service.catalog.product.ProductService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.Map;
import java.util.UUID;

/**
 * Controller para gestão de imagens vinculadas a produtos específicos.
 * Delega o processamento para o ProductService.
 */
@RestController
@RequestMapping("/api/products/{productId}/image")
@RequiredArgsConstructor
public class ProductImageController {

    private final ProductService productService;

    /**
     * Realiza o upload de uma imagem para um produto específico.
     * 
     * @param productId ID do produto.
     * @param file Arquivo de imagem.
     * @return URL da imagem armazenada.
     */
    @PostMapping
    public ResponseEntity<String> uploadImage(@PathVariable UUID productId,
                                              @RequestParam("file") MultipartFile file) {
        // Aproveita o serviço de produto para garantir consistência e validação
        Map<String, Object> result = productService.uploadImage(file);
        return ResponseEntity.ok((String) result.get("url"));
    }
}
