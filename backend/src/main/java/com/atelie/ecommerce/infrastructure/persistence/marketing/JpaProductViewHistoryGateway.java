package com.atelie.ecommerce.infrastructure.persistence.marketing;

import com.atelie.ecommerce.domain.marketing.ProductViewHistory;
import com.atelie.ecommerce.domain.marketing.ProductViewHistoryGateway;
import com.atelie.ecommerce.infrastructure.persistence.marketing.entity.ProductViewHistoryEntity;
import com.atelie.ecommerce.infrastructure.persistence.product.JpaProductRepository;
import com.atelie.ecommerce.infrastructure.persistence.auth.JpaUserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Implementação JPA do gateway de histórico de visualização de produtos.
 * Converte entre entities JPA e modelos de domínio.
 */
@Component
@RequiredArgsConstructor
public class JpaProductViewHistoryGateway implements ProductViewHistoryGateway {

    private final JpaProductViewHistoryRepository historyRepository;
    private final JpaProductRepository productRepository;
    private final JpaUserRepository userRepository;

    @Override
    public List<ProductViewHistory> findByUserIdOrderByViewedAtDesc(UUID userId) {
        return historyRepository.findByUserIdOrderByViewedAtDesc(userId).stream()
                .map(this::toDomain)
                .collect(Collectors.toList());
    }

    @Override
    public Page<ProductViewHistory> findByUserIdOrderByViewedAtDesc(UUID userId, Pageable pageable) {
        return historyRepository.findByUserIdOrderByViewedAtDesc(userId, pageable)
                .map(this::toDomain);
    }

    @Override
    @Transactional
    public ProductViewHistory save(UUID userId, UUID productId) {
        var product = productRepository.findById(productId)
                .orElseThrow(() -> new com.atelie.ecommerce.api.common.exception.NotFoundException("Produto não encontrado."));
        var user = userRepository.findById(userId)
                .orElseThrow(() -> new com.atelie.ecommerce.api.common.exception.NotFoundException("Usuário não encontrado."));

        var history = ProductViewHistoryEntity.builder()
                .id(new ProductViewHistoryEntity.HistoryId(userId, productId))
                .product(product)
                .user(user)
                .viewedAt(LocalDateTime.now())
                .build();

        var saved = historyRepository.save(history);
        return new ProductViewHistory(
                saved.getId().getUserId(),
                saved.getId().getProductId(),
                saved.getViewedAt());
    }

    @Override
    @Transactional
    public void deleteAllByUserId(UUID userId) {
        historyRepository.deleteByUserId(userId);
    }
  
    private ProductViewHistory toDomain(ProductViewHistoryEntity entity) {
        return new ProductViewHistory(
                entity.getId().getUserId(),
                entity.getId().getProductId(),
                entity.getViewedAt()
        );
    }
}
