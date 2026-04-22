package com.atelie.ecommerce.infrastructure.persistence.product.repository;


import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;
import com.atelie.ecommerce.domain.catalog.model.Product;
import com.atelie.ecommerce.domain.catalog.repository.ProductRepository;
import com.atelie.ecommerce.infrastructure.persistence.product.JpaProductRepository;
import com.atelie.ecommerce.infrastructure.persistence.product.entity.ProductEntity;
import lombok.RequiredArgsConstructor;
@Component
@RequiredArgsConstructor
public class JpaProductRepositoryAdapter implements ProductRepository {

    private final JpaProductRepository jpaProductRepository;

    @Override
    public Optional<Product> findById(UUID productId) {
        return jpaProductRepository.findById(productId).map(this::toDomain);
    }

    @Override
    public List<Product> findAll() {
        return jpaProductRepository.findAll().stream()
                .map(this::toDomain)
                .collect(Collectors.toList());
    }

    @Override
    public Product save(Product product) {
        // Full implementation would require mapping back to ProductEntity
        // For now, focusing on read/use for Cart refactoring
        throw new UnsupportedOperationException("Save not implemented in adapter yet");
    }

    @Override
    public void deleteById(UUID productId) {
        jpaProductRepository.deleteById(productId);
    }

    private Product toDomain(ProductEntity entity) {
        return Product.builder()
                .productId(entity.getId())
                .name(entity.getName())
                .description(entity.getDescription())
                .price(entity.getPrice())
                .active(entity.isActive())
                .media(entity.getMedia() != null ? entity.getMedia().stream()
                        .map(m -> com.atelie.ecommerce.domain.catalog.model.ProductMedia.builder()
                                .mediaUrl(m.getUrl())
                                .type(m.getType())
                                .isMain(m.getIsCover())
                                .build())
                        .collect(Collectors.toList()) : java.util.Collections.emptyList())
                .build();
    }
}
