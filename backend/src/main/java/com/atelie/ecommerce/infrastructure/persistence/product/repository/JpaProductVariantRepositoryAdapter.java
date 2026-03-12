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

    @Override
    public Optional<ProductVariant> findById(UUID id) {
        return jpaProductVariantRepository.findById(id).map(this::toDomain);
    }

    @Override
    public Optional<ProductVariant> findBySku(String sku) {
        // Requires findBySku in JpaProductVariantRepository
        throw new UnsupportedOperationException("Not implemented yet");
    }

    @Override
    public List<ProductVariant> findByProductId(UUID productId) {
        return jpaProductVariantRepository.findByProductId(productId).stream()
                .map(this::toDomain)
                .collect(Collectors.toList());
    }

    @Override
    public ProductVariant save(ProductVariant variant) {
        throw new UnsupportedOperationException("Save not implemented in adapter yet");
    }

    private ProductVariant toDomain(ProductVariantEntity entity) {
        return ProductVariant.builder()
                .id(entity.getId())
                .productId(entity.getProduct().getId())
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
