package com.atelie.ecommerce.api.marketing;

import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.atelie.ecommerce.application.dto.marketing.ProductSubscriptionRequest;
import com.atelie.ecommerce.application.dto.marketing.ProductSubscriptionResponse;
import com.atelie.ecommerce.application.security.UserPrincipal;
import com.atelie.ecommerce.application.service.marketing.ProductSubscriptionService;
import com.atelie.ecommerce.domain.exception.UnauthorizedException;
import com.atelie.ecommerce.domain.marketing.model.ProductSubscription;





/**
 * Controller para gerenciamento de assinaturas recorrentes de produtos.
 */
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
                .map(ProductSubscriptionResponse::fromDomain)
                .collect(Collectors.toList());
    }

    @PostMapping
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ProductSubscriptionResponse> createSubscription(
            @Valid @RequestBody ProductSubscriptionRequest request, 
            Authentication authentication) {
        
        UUID userId = getAuthenticatedUserId(authentication);
        ProductSubscription subscription = subscriptionService.createSubscription(
            userId, 
            request.productId(), 
            request.frequencyDays()
        );
        return ResponseEntity.status(HttpStatus.CREATED).body(ProductSubscriptionResponse.fromDomain(subscription));
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("isAuthenticated()")
    public ProductSubscriptionResponse updateStatus(
            @PathVariable UUID id, 
            @RequestParam String status, 
            Authentication authentication) {
        
        UUID userId = getAuthenticatedUserId(authentication);
        boolean isAdmin = authentication.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));

        ProductSubscription subscription = subscriptionService.updateStatus(userId, id, status, isAdmin);
        return ProductSubscriptionResponse.fromDomain(subscription);
    }
    
    private UUID getAuthenticatedUserId(Authentication authentication) {
        if (authentication == null || !(authentication.getPrincipal() instanceof UserPrincipal principal)) {
            throw new UnauthorizedException("Usuário não autenticado");
        }
        return UUID.fromString(principal.getId());
    }
}
