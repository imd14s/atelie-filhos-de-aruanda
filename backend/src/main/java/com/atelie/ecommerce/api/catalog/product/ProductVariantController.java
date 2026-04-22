package com.atelie.ecommerce.api.catalog.product;

import java.util.UUID;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.atelie.ecommerce.api.catalog.product.mapper.ProductResponseMapper;
import com.atelie.ecommerce.application.dto.catalog.product.CreateVariantRequest;
import com.atelie.ecommerce.application.dto.catalog.product.ProductVariantResponse;
import com.atelie.ecommerce.application.service.catalog.product.ProductVariantService;
import com.atelie.ecommerce.domain.catalog.model.ProductVariant;



/**
 * Controller para gestão de variantes de produtos.
 * Segue o padrão RESTful entity separa as preocupações de domínio entity representação (API).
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
        ProductVariant variant = service.create(productId, request);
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
    public ResponseEntity<Page<ProductVariantResponse>> listAll(
            @PathVariable UUID productId,
            Pageable pageable) {
        return ResponseEntity.ok(service.listByProduct(productId, pageable)
                .map(responseMapper::toVariantResponse));
    }
}
