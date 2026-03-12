package com.atelie.ecommerce.api.dashboard;

import com.atelie.ecommerce.api.catalog.product.dto.ProductResponse;
import com.atelie.ecommerce.infrastructure.persistence.product.entity.ProductEntity;
import com.atelie.ecommerce.infrastructure.persistence.product.JpaProductRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/dashboard/products")
public class ProductManagementController {

    private final JpaProductRepository productRepository;

    public ProductManagementController(JpaProductRepository productRepository) {
        this.productRepository = productRepository;
    }

    @GetMapping
    public org.springframework.data.domain.Page<ProductResponse> listAll(org.springframework.data.domain.Pageable pageable) {
        return productRepository.findAll(pageable).map(this::toResponse);
    }

    // Simplificado para Dashboard (admin vê tudo)
    private ProductResponse toResponse(ProductEntity entity) {
        return ProductResponse.builder()
                .id(entity.getId())
                .name(entity.getName())
                .description(entity.getDescription())
                .price(entity.getPrice())
                .categoryId(entity.getCategoryId())
                .active(entity.getActive())
                .imageUrl(entity.getImageUrl())
                .build();
    }

    @PutMapping("/{id}/toggle-alert")
    public ResponseEntity<ProductResponse> toggleAlert(@PathVariable UUID id) {
        ProductEntity product = productRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Produto não encontrado"));
        product.setAlertEnabled(!Boolean.TRUE.equals(product.getAlertEnabled()));
        ProductEntity saved = productRepository.save(product);
        return ResponseEntity.ok(toResponse(saved));
    }
}
