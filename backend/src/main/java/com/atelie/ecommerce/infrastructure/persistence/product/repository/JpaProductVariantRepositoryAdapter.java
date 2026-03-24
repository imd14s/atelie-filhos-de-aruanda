package com.atelie.ecommerce.infrastructure.persistence.product.repository;

import com.atelie.ecommerce.domain.catalog.model.ProductVariant;
import com.atelie.ecommerce.domain.catalog.repository.ProductVariantRepository;
import com.atelie.ecommerce.infrastructure.persistence.product.JpaProductVariantRepository;
import com.atelie.ecommerce.infrastructure.persistence.product.ProductVariantEntity;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
public class JpaProductVariantRepositoryAdapter implements ProductVariantRepository {

    private final JpaProductVariantRepository jpaProductVariantRepository;
    private final com.atelie.ecommerce.infrastructure.persistence.product.JpaProductRepository jpaProductRepository;

    @Override
    public Optional<ProductVariant> findById(UUID id) {
        return jpaProductVariantRepository.findById(id).map(this::toDomain);
    }

    @Override
    public Optional<ProductVariant> findBySku(String sku) {
        return jpaProductVariantRepository.findBySku(sku).map(this::toDomain);
    }

    @Override
    public List<ProductVariant> findByProductId(UUID productId) {
        return jpaProductVariantRepository.findByProductId(productId).stream()
                .map(this::toDomain)
                .collect(Collectors.toList());
    }

    @Override
    public ProductVariant save(ProductVariant variant) {
        ProductVariantEntity entity;
        if (variant.getId() != null) {
            entity = jpaProductVariantRepository.findById(variant.getId())
                    .orElseGet(() -> {
                        ProductVariantEntity e = new ProductVariantEntity();
                        e.setId(variant.getId());
                        return e;
                    });
        } else {
            entity = new ProductVariantEntity();
        }

        if (entity.getProduct() == null && variant.getProductId() != null) {
            entity.setProduct(jpaProductRepository.findById(variant.getProductId())
                    .orElseThrow(() -> new RuntimeException("Product not found with ID: " + variant.getProductId())));
        }

        entity.setSku(variant.getSku());
        entity.setName(variant.getName());
        entity.setDescription(variant.getDescription());
        entity.setPrice(variant.getPrice());
        entity.setStockQuantity(variant.getStockQuantity());
        entity.setActive(variant.getActive());
        entity.setIsMain(variant.getIsMain());

        ProductVariantEntity saved = jpaProductVariantRepository.save(entity);
        return toDomain(saved);
    }

    private ProductVariant toDomain(ProductVariantEntity entity) {
        return ProductVariant.builder()
                .id(entity.getId())
                .productId(entity.getProduct() != null ? entity.getProduct().getId() : null)
                .sku(entity.getSku())
                .name(entity.getName())
                .description(entity.getDescription())
                .price(entity.getPrice())
                .stockQuantity(entity.getStockQuantity())
                .active(entity.getActive())
                .isMain(entity.getIsMain())
                .build();
    }
}
