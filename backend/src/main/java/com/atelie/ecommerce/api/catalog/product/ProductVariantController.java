package com.atelie.ecommerce.api.catalog.product;

import com.atelie.ecommerce.application.dto.catalog.product.CreateVariantRequest;
import com.atelie.ecommerce.application.dto.catalog.product.ProductVariantResponse;
import com.atelie.ecommerce.api.catalog.product.mapper.ProductResponseMapper;
import com.atelie.ecommerce.application.service.catalog.product.ProductVariantService;
import com.atelie.ecommerce.domain.catalog.model.ProductVariant;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

/**
 * Controller para gestão de variantes de produtos.
 * Segue o padrão RESTful e separa as preocupações de domínio e representação (API).
 */
@RestController
@RequestMapping("/api/products")
@RequiredArgsConstructor
public class ProductVariantController {

    private final ProductVariantService service;
    private final ProductResponseMapper responseMapper;

    /**
     * Adiciona uma nova variante a um produto existente.
     * 
     * @param productId ID do produto pai.
     * @param request Dados da nova variante.
     * @return DTO de resposta da variante criada.
     */
    @PostMapping("/{productId}/variants")
    @org.springframework.security.access.prepost.PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ProductVariantResponse> create(
            @PathVariable UUID productId,
            @RequestBody @Valid CreateVariantRequest request) {
        var domain = new com.atelie.ecommerce.domain.catalog.product.dto.CreateVariantRequest(
            request.sku(), request.gtin(), request.price(), request.initialStock(), request.color(), request.size()
        );
        ProductVariant variant = service.create(productId, domain);
        return ResponseEntity.ok(responseMapper.toVariantResponse(variant));
    }

    /**
     * Lista todas as variantes de um produto específico.
     * 
     * @param productId ID do produto pai.
     * @param pageable Informação de paginação.
     * @return Página de DTOs de resposta das variantes.
     */
    @GetMapping("/{productId}/variants")
    public ResponseEntity<Page<ProductVariantResponse>> list(
            @PathVariable UUID productId,
            Pageable pageable) {
        return ResponseEntity.ok(service.listByProduct(productId, pageable)
                .map(responseMapper::toVariantResponse));
    }
}
