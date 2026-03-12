package com.atelie.ecommerce.application.service.marketing;

import com.atelie.ecommerce.domain.marketing.model.ProductQuestion;
import com.atelie.ecommerce.infrastructure.persistence.auth.JpaUserRepository;
import com.atelie.ecommerce.infrastructure.persistence.auth.entity.UserEntity;
import com.atelie.ecommerce.infrastructure.persistence.marketing.JpaProductQuestionRepository;
import com.atelie.ecommerce.infrastructure.persistence.marketing.entity.ProductQuestionEntity;
import com.atelie.ecommerce.infrastructure.persistence.product.JpaProductRepository;
import com.atelie.ecommerce.infrastructure.persistence.product.entity.ProductEntity;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ProductQuestionService {

    private final JpaProductQuestionRepository questionRepository;
    private final JpaProductRepository productRepository;
    private final JpaUserRepository userRepository;

    @Transactional(readOnly = true)
    public List<ProductQuestion> findByUserId(UUID userId) {
        return questionRepository.findByUserId(userId).stream()
                .map(this::toDomain)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<ProductQuestion> findByProductId(UUID productId) {
        return questionRepository.findByProductId(productId).stream()
                .map(this::toDomain)
                .collect(Collectors.toList());
    }

    @Transactional
    public ProductQuestion askQuestion(UUID productId, UUID userId, String questionText) {
        ProductEntity product = productRepository.findById(productId)
                .orElseThrow(() -> new com.atelie.ecommerce.api.common.exception.NotFoundException("Product not found"));
        UserEntity user = userRepository.findById(userId)
                .orElseThrow(() -> new com.atelie.ecommerce.api.common.exception.NotFoundException("User not found"));

        ProductQuestionEntity question = ProductQuestionEntity.builder()
                .product(product)
                .user(user)
                .question(questionText)
                .status("PENDING")
                .createdAt(LocalDateTime.now())
                .build();

        return toDomain(questionRepository.save(question));
    }

    private ProductQuestion toDomain(ProductQuestionEntity entity) {
        return ProductQuestion.builder()
                .id(entity.getId())
                .productId(entity.getProduct() != null ? entity.getProduct().getId() : null)
                .userId(entity.getUser() != null ? entity.getUser().getId() : null)
                .userName(entity.getUser() != null ? entity.getUser().getName() : null)
                .question(entity.getQuestion())
                .answer(entity.getAnswer())
                .status(entity.getStatus())
                .createdAt(entity.getCreatedAt())
                .updatedAt(entity.getCreatedAt()) // Fallback consistent with original controller
                .build();
    }
}
