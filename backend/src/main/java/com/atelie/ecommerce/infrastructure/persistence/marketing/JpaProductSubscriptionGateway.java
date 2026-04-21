package com.atelie.ecommerce.infrastructure.persistence.marketing;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

import org.springframework.stereotype.Component;

import com.atelie.ecommerce.domain.marketing.gateway.ProductSubscriptionGateway;
import com.atelie.ecommerce.domain.marketing.model.ProductSubscription;
import com.atelie.ecommerce.infrastructure.persistence.auth.JpaUserRepository;
import com.atelie.ecommerce.infrastructure.persistence.marketing.entity.ProductSubscriptionEntity;
import com.atelie.ecommerce.infrastructure.persistence.product.JpaProductRepository;

@Component
public class JpaProductSubscriptionGateway implements ProductSubscriptionGateway {

    private final JpaProductSubscriptionRepository repository;
    private final JpaProductRepository productRepository;
    private final JpaUserRepository userRepository;

    public JpaProductSubscriptionGateway(JpaProductSubscriptionRepository repository,
                                         JpaProductRepository productRepository,
                                         JpaUserRepository userRepository) {
        this.repository = repository;
        this.productRepository = productRepository;
        this.userRepository = userRepository;
    }

    @Override
    public ProductSubscription save(ProductSubscription subscription) {
        ProductSubscriptionEntity entity = toEntity(subscription);
        ProductSubscriptionEntity saved = repository.save(entity);
        return toDomain(saved);
    }

    @Override
    public Optional<ProductSubscription> findById(UUID id) {
        return repository.findById(id).map(this::toDomain);
    }

    @Override
    public List<ProductSubscription> findByUserId(UUID userId) {
        return repository.findByUserId(userId).stream()
                .map(this::toDomain)
                .collect(Collectors.toList());
    }

    private ProductSubscription toDomain(ProductSubscriptionEntity entity) {
        if (entity == null) return null;
        return ProductSubscription.builder()
                .id(entity.getId())
                .userId(entity.getUser() != null ? entity.getUser().getId() : null)
                .productId(entity.getProduct() != null ? entity.getProduct().getId() : null)
                .frequencyDays(entity.getFrequencyDays())
                .nextDelivery(entity.getNextDelivery())
                .status(entity.getStatus())
                .price(entity.getPrice())
                .createdAt(entity.getCreatedAt())
                .updatedAt(entity.getUpdatedAt())
                .build();
    }

    private ProductSubscriptionEntity toEntity(ProductSubscription domain) {
        if (domain == null) return null;
        
        var entityBuilder = ProductSubscriptionEntity.builder()
                .id(domain.getId())
                .frequencyDays(domain.getFrequencyDays())
                .nextDelivery(domain.getNextDelivery())
                .status(domain.getStatus())
                .price(domain.getPrice())
                .createdAt(domain.getCreatedAt())
                .updatedAt(domain.getUpdatedAt());

        if (domain.getUserId() != null) {
            userRepository.findById(domain.getUserId()).ifPresent(entityBuilder::user);
        }

        if (domain.getProductId() != null) {
            productRepository.findById(domain.getProductId()).ifPresent(entityBuilder::product);
        }

        return entityBuilder.build();
    }

    @Override
    public void delete(UUID userId, UUID productId) {
        repository.findByUserId(userId).stream()
                .filter(s -> s.getProduct().getId().equals(productId))
                .findFirst()
                .ifPresent(repository::delete);
    }

    @Override
    public void deleteByUserId(UUID userId) {
        repository.deleteByUserId(userId);
    }
}
