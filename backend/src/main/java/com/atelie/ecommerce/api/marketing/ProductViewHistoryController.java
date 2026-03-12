package com.atelie.ecommerce.api.marketing;

import com.atelie.ecommerce.api.marketing.dto.ProductViewHistoryResponse;
import com.atelie.ecommerce.infrastructure.persistence.marketing.JpaProductViewHistoryRepository;
import com.atelie.ecommerce.infrastructure.persistence.marketing.entity.ProductViewHistoryEntity;
import com.atelie.ecommerce.infrastructure.persistence.product.JpaProductRepository;
import com.atelie.ecommerce.infrastructure.persistence.auth.JpaUserRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.UUID;
import java.time.LocalDateTime;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/history")
public class ProductViewHistoryController {

    private final JpaProductViewHistoryRepository historyRepository;
    private final JpaProductRepository productRepository;
    private final JpaUserRepository userRepository;

    public ProductViewHistoryController(JpaProductViewHistoryRepository historyRepository,
            JpaProductRepository productRepository,
            JpaUserRepository userRepository) {
        this.historyRepository = historyRepository;
        this.productRepository = productRepository;
        this.userRepository = userRepository;
    }

    private UUID getUserId(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()) {
            throw new RuntimeException("User not authenticated");
        }
        
        Object principal = authentication.getPrincipal();
        if (principal instanceof com.atelie.ecommerce.infrastructure.security.UserPrincipal userPrincipal) {
            return UUID.fromString(userPrincipal.getId());
        }
        
        // Em casos de teste ou outros tipos de principal, tenta o name como fallback
        return UUID.fromString(authentication.getName());
    }

    @GetMapping("/my")
    public List<ProductViewHistoryResponse> getMyHistory(Authentication authentication) {
        UUID userId = getUserId(authentication);
        return historyRepository.findByUserIdOrderByViewedAtDesc(userId).stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    @PostMapping
    public ResponseEntity<ProductViewHistoryResponse> recordView(@RequestBody HistoryRequest request, Authentication authentication) {
        UUID authUserId = getUserId(authentication);

        var product = productRepository.findById(request.productId())
                .orElseThrow(() -> new RuntimeException("Product not found"));
        var user = userRepository.findById(authUserId)
                .orElseThrow(() -> new RuntimeException("User not found"));

        var history = ProductViewHistoryEntity.builder()
                .id(new ProductViewHistoryEntity.HistoryId(authUserId, request.productId()))
                .product(product)
                .user(user)
                .viewedAt(LocalDateTime.now())
                .build();

        return ResponseEntity.ok(toResponse(historyRepository.save(history)));
    }

    @DeleteMapping("/my")
    public ResponseEntity<Void> clearHistory(Authentication authentication) {
        UUID authUserId = getUserId(authentication);

        var userHistory = historyRepository.findByUserIdOrderByViewedAtDesc(authUserId);
        historyRepository.deleteAll(userHistory);
        return ResponseEntity.noContent().build();
    }

    private ProductViewHistoryResponse toResponse(ProductViewHistoryEntity entity) {
        if (entity == null) return null;
        return new ProductViewHistoryResponse(
            entity.getUser() != null ? entity.getUser().getId() : null,
            entity.getProduct() != null ? entity.getProduct().getId() : null,
            entity.getViewedAt()
        );
    }

    public record HistoryRequest(UUID productId) {
    }
}
