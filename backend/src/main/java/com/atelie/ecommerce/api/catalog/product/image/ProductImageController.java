package com.atelie.ecommerce.api.catalog.product.image;

import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import com.atelie.ecommerce.application.service.catalog.product.ProductService;
import com.atelie.ecommerce.domain.catalog.model.ProductImageResponse;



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
     * @return DTO com ID entity URL da imagem armazenada.
     */
    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ProductImageResponse> uploadImage(@PathVariable UUID productId,
                                                           @RequestParam("file") MultipartFile file) {
        // Aproveita o serviço de produto para garantir consistência entity validação
        return ResponseEntity.ok(productService.uploadImage(file));
    }
}
