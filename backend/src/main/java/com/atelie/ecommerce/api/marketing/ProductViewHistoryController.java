package com.atelie.ecommerce.api.marketing;

import com.atelie.ecommerce.api.marketing.dto.ProductViewHistoryResponse;
import com.atelie.ecommerce.infrastructure.persistence.marketing.JpaProductViewHistoryRepository;
import com.atelie.ecommerce.infrastructure.persistence.marketing.entity.ProductViewHistoryEntity;
import com.atelie.ecommerce.infrastructure.persistence.product.JpaProductRepository;
import com.atelie.ecommerce.infrastructure.persistence.auth.JpaUserRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;
import java.util.UUID;
import java.time.LocalDateTime;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/history")
@Transactional(readOnly = true)
public class ProductViewHistoryController {

    private final JpaProductViewHistoryRepository historyRepository;
    private final JpaProductRepository productRepository;
    private final JpaUserRepository userRepository;
    private final com.atelie.ecommerce.api.catalog.product.mapper.ProductResponseMapper productMapper;
    private final com.atelie.ecommerce.application.service.catalog.product.ProductService productService;
    private final com.atelie.ecommerce.api.marketing.mapper.ProductViewHistoryMapper historyMapper;

    public ProductViewHistoryController(JpaProductViewHistoryRepository historyRepository,
            JpaProductRepository productRepository,
            JpaUserRepository userRepository,
            com.atelie.ecommerce.api.catalog.product.mapper.ProductResponseMapper productMapper,
            com.atelie.ecommerce.application.service.catalog.product.ProductService productService,
            com.atelie.ecommerce.api.marketing.mapper.ProductViewHistoryMapper historyMapper) {
        this.historyRepository = historyRepository;
        this.productRepository = productRepository;
        this.userRepository = userRepository;
        this.productMapper = productMapper;
        this.productService = productService;
        this.historyMapper = historyMapper;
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
                .map(entity -> {
                    var dto = historyMapper.toResponse(entity);
                    var productDomain = productService.findById(entity.getProduct().getId());
                    return new ProductViewHistoryResponse(
                        dto.userId(),
                        dto.productId(),
                        productMapper.toResponse(productDomain),
                        dto.viewedAt()
                    );
                })
                .collect(Collectors.toList());
    }

    @PostMapping
    @Transactional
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

        var saved = historyRepository.save(history);
        var dto = historyMapper.toResponse(saved);
        var productDomain = productService.findById(saved.getProduct().getId());
        return ResponseEntity.ok(new ProductViewHistoryResponse(
            dto.userId(),
            dto.productId(),
            productMapper.toResponse(productDomain),
            dto.viewedAt()
        ));
    }

    @DeleteMapping("/my")
    @Transactional
    public ResponseEntity<Void> clearHistory(Authentication authentication) {
        UUID authUserId = getUserId(authentication);

        var userHistory = historyRepository.findByUserIdOrderByViewedAtDesc(authUserId);
        historyRepository.deleteAll(userHistory);
        return ResponseEntity.noContent().build();
    }


    public record HistoryRequest(UUID productId) {
    }
}
