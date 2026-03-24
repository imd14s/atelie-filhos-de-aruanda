package com.atelie.ecommerce.api.catalog.product;

import com.atelie.ecommerce.api.catalog.product.dto.CreateVariantRequest;
import com.atelie.ecommerce.application.service.catalog.product.ProductVariantService;
import com.atelie.ecommerce.infrastructure.persistence.product.ProductVariantEntity;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.atelie.ecommerce.api.catalog.product.dto.ProductVariantResponse;
import java.util.ArrayList;
import java.util.stream.Collectors;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/products")
public class ProductVariantController {

    private final ProductVariantService service;

    public ProductVariantController(ProductVariantService service) {
        this.service = service;
    }

    @PostMapping("/{productId}/variants")
    public ResponseEntity<ProductVariantResponse> create(
            @PathVariable UUID productId,
            @RequestBody @Valid CreateVariantRequest request) {
        return ResponseEntity.ok(toResponse(service.create(productId, request)));
    }

    @GetMapping("/{productId}/variants")
    public ResponseEntity<List<ProductVariantResponse>> list(@PathVariable UUID productId) {
        return ResponseEntity.ok(service.listByProduct(productId)
                .stream()
                .map(this::toResponse)
                .collect(Collectors.toList()));
    }

    private ProductVariantResponse toResponse(ProductVariantEntity variant) {
        if (variant == null) return null;
        return ProductVariantResponse.builder()
                .id(variant.getId())
                .sku(variant.getSku())
                .gtin(variant.getGtin())
                .price(variant.getPrice())
                .originalPrice(variant.getOriginalPrice())
                .stockQuantity(variant.getStockQuantity())
                .color(variant.getColor())
                .size(variant.getSize())
                .imageUrl(variant.getImageUrl())
                .images(variant.getImages() != null ? new ArrayList<>(variant.getImages()) : new ArrayList<>())
                .active(variant.getActive())
                .createdAt(variant.getCreatedAt())
                .updatedAt(variant.getUpdatedAt())
                .build();
    }
}
