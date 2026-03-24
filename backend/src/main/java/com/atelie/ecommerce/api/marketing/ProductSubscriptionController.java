package com.atelie.ecommerce.api.marketing;

import com.atelie.ecommerce.api.marketing.dto.ProductSubscriptionResponse;
import com.atelie.ecommerce.infrastructure.persistence.marketing.JpaProductSubscriptionRepository;
import com.atelie.ecommerce.infrastructure.persistence.marketing.entity.ProductSubscriptionEntity;
import com.atelie.ecommerce.infrastructure.persistence.product.JpaProductRepository;
import com.atelie.ecommerce.infrastructure.persistence.auth.JpaUserRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/product-subscriptions")
public class ProductSubscriptionController {

    private final JpaProductSubscriptionRepository subscriptionRepository;
    private final JpaProductRepository productRepository;
    private final JpaUserRepository userRepository;

    public ProductSubscriptionController(JpaProductSubscriptionRepository subscriptionRepository,
            JpaProductRepository productRepository,
            JpaUserRepository userRepository) {
        this.subscriptionRepository = subscriptionRepository;
        this.productRepository = productRepository;
        this.userRepository = userRepository;
    }

    @GetMapping("/my")
    public List<ProductSubscriptionResponse> getMySubscriptions(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()) {
            throw new RuntimeException("User not authenticated");
        }
        UUID userId = UUID.fromString(authentication.getName());
        return subscriptionRepository.findByUserId(userId).stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    @PostMapping
    public ResponseEntity<ProductSubscriptionResponse> createSubscription(@RequestBody SubscriptionRequest request, Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()) {
            return ResponseEntity.status(401).build();
        }
        UUID authUserId = UUID.fromString(authentication.getName());

        var product = productRepository.findById(request.productId())
                .orElseThrow(() -> new RuntimeException("Product not found"));
        var user = userRepository.findById(authUserId)
                .orElseThrow(() -> new RuntimeException("User not found"));

        var subscription = ProductSubscriptionEntity.builder()
                .product(product)
                .user(user)
                .frequencyDays(request.frequencyDays())
                .nextDelivery(LocalDate.now().plusDays(request.frequencyDays() != null ? request.frequencyDays() : 30))
                .status("ACTIVE")
                .price(product.getPrice())
                .createdAt(LocalDateTime.now())
                .build();

        return ResponseEntity.ok(toResponse(subscriptionRepository.save(subscription)));
    }

    @PatchMapping("/{id}/status")
    public ResponseEntity<ProductSubscriptionResponse> updateStatus(@PathVariable UUID id, @RequestParam String status, Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()) {
            return ResponseEntity.status(401).build();
        }
        var subscription = subscriptionRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Subscription not found"));
        
        // Ownership Validation (IDOR Protection)
        UUID authUserId = UUID.fromString(authentication.getName());
        boolean isAdmin = authentication.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
        if (!isAdmin && (subscription.getUser() == null || !subscription.getUser().getId().equals(authUserId))) {
            return ResponseEntity.status(403).build(); // Forbidden
        }

        subscription.setStatus(status);
        subscription.setUpdatedAt(LocalDateTime.now());
        return ResponseEntity.ok(toResponse(subscriptionRepository.save(subscription)));
    }

    private ProductSubscriptionResponse toResponse(ProductSubscriptionEntity entity) {
        if (entity == null) return null;
        return new ProductSubscriptionResponse(
            entity.getId(),
            entity.getProduct() != null ? entity.getProduct().getId() : null,
            entity.getUser() != null ? entity.getUser().getId() : null,
            entity.getFrequencyDays(),
            entity.getNextDelivery(),
            entity.getStatus(),
            entity.getPrice(),
            entity.getCreatedAt(),
            entity.getUpdatedAt()
        );
    }

    public record SubscriptionRequest(UUID productId, Integer frequencyDays) {
    }
}
