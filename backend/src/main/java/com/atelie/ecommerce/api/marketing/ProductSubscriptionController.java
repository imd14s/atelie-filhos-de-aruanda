package com.atelie.ecommerce.api.marketing;

import com.atelie.ecommerce.api.marketing.dto.ProductSubscriptionResponse;
import com.atelie.ecommerce.application.service.marketing.ProductSubscriptionService;
import com.atelie.ecommerce.domain.marketing.model.ProductSubscription;
import com.atelie.ecommerce.application.security.UserPrincipal;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/product-subscriptions")
public class ProductSubscriptionController {

    private final ProductSubscriptionService subscriptionService;

    public ProductSubscriptionController(ProductSubscriptionService subscriptionService) {
        this.subscriptionService = subscriptionService;
    }

    @GetMapping("/my")
    @PreAuthorize("isAuthenticated()")
    public List<ProductSubscriptionResponse> getMySubscriptions(Authentication authentication) {
        UUID userId = getAuthenticatedUserId(authentication);
        return subscriptionService.getMySubscriptions(userId).stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    @PostMapping
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ProductSubscriptionResponse> createSubscription(@RequestBody SubscriptionRequest request, Authentication authentication) {
        UUID userId = getAuthenticatedUserId(authentication);

        try {
            ProductSubscription subscription = subscriptionService.createSubscription(userId, request.productId(), request.frequencyDays());
            return ResponseEntity.ok(toResponse(subscription));
        } catch (IllegalArgumentException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, e.getMessage());
        }
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ProductSubscriptionResponse> updateStatus(@PathVariable UUID id, @RequestParam String status, Authentication authentication) {
        UUID userId = getAuthenticatedUserId(authentication);
        boolean isAdmin = authentication.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));

        try {
            ProductSubscription subscription = subscriptionService.updateStatus(userId, id, status, isAdmin);
            return ResponseEntity.ok(toResponse(subscription));
        } catch (IllegalArgumentException e) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, e.getMessage());
        } catch (SecurityException e) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, e.getMessage());
        }
    }

    private ProductSubscriptionResponse toResponse(ProductSubscription domain) {
        if (domain == null) return null;
        return new ProductSubscriptionResponse(
            domain.getId(),
            domain.getProductId(),
            domain.getUserId(),
            domain.getFrequencyDays(),
            domain.getNextDelivery(),
            domain.getStatus(),
            domain.getPrice(),
            domain.getCreatedAt(),
            domain.getUpdatedAt()
        );
    }
    
    private UUID getAuthenticatedUserId(Authentication authentication) {
        if (authentication == null || !(authentication.getPrincipal() instanceof UserPrincipal principal)) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "User not authenticated");
        }
        return UUID.fromString(principal.getId());
    }

    public record SubscriptionRequest(UUID productId, Integer frequencyDays) {
    }
}
