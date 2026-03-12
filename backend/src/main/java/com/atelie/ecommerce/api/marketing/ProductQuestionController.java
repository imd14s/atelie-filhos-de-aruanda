package com.atelie.ecommerce.api.marketing;

import com.atelie.ecommerce.api.marketing.dto.ProductQuestionResponse;
import com.atelie.ecommerce.infrastructure.persistence.marketing.JpaProductQuestionRepository;
import com.atelie.ecommerce.infrastructure.persistence.marketing.entity.ProductQuestionEntity;
import com.atelie.ecommerce.infrastructure.persistence.product.JpaProductRepository;
import com.atelie.ecommerce.infrastructure.persistence.auth.JpaUserRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/questions")
public class ProductQuestionController {

    private final JpaProductQuestionRepository questionRepository;
    private final JpaProductRepository productRepository;
    private final JpaUserRepository userRepository;

    public ProductQuestionController(JpaProductQuestionRepository questionRepository,
            JpaProductRepository productRepository,
            JpaUserRepository userRepository) {
        this.questionRepository = questionRepository;
        this.productRepository = productRepository;
        this.userRepository = userRepository;
    }

    @GetMapping
    public List<ProductQuestionResponse> getMyQuestions(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()) {
            throw new RuntimeException("User not authenticated");
        }
        UUID userId = UUID.fromString(authentication.getName()); // Usando getName que armazena o id do usuário
        return questionRepository.findByUserId(userId).stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    @GetMapping("/product/{productId}")
    public List<ProductQuestionResponse> getProductQuestions(@PathVariable UUID productId) {
        return questionRepository.findByProductId(productId).stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    @PostMapping
    public ResponseEntity<ProductQuestionResponse> askQuestion(@RequestBody QuestionRequest request, Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()) {
            return ResponseEntity.status(401).build();
        }
        UUID authUserId = UUID.fromString(authentication.getName());
        
        var product = productRepository.findById(request.productId())
                .orElseThrow(() -> new RuntimeException("Product not found"));
        var user = userRepository.findById(authUserId)
                .orElseThrow(() -> new RuntimeException("User not found"));

        var question = ProductQuestionEntity.builder()
                .product(product)
                .user(user)
                .question(request.question())
                .status("PENDING")
                .createdAt(LocalDateTime.now())
                .build();

        return ResponseEntity.ok(toResponse(questionRepository.save(question)));
    }

    private ProductQuestionResponse toResponse(ProductQuestionEntity entity) {
        if (entity == null) return null;
        return new ProductQuestionResponse(
                entity.getId(),
                entity.getProduct() != null ? entity.getProduct().getId() : null,
                entity.getUser() != null ? entity.getUser().getId() : null,
                entity.getUser() != null ? entity.getUser().getName() : null, // Mapeando o  nome do user corretamente
                entity.getQuestion(),
                entity.getAnswer(),
                entity.getStatus(),
                entity.getCreatedAt(),
                entity.getCreatedAt() // Como não há updatedAt na Entity, fallback pro createdAt ou null
        );
    }

    // O userId foi removido pois não confiamos mais na requisição do cliente para ações de autoria.
    public record QuestionRequest(UUID productId, String question) {
    }
}
