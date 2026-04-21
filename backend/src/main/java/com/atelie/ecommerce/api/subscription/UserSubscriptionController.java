package com.atelie.ecommerce.api.subscription;

import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.atelie.ecommerce.api.subscription.mapper.UserSubscriptionMapper;
import com.atelie.ecommerce.application.dto.subscription.SubscriptionRequestDTO;
import com.atelie.ecommerce.application.dto.subscription.UserSubscriptionResponse;
import com.atelie.ecommerce.application.security.UserPrincipal;
import com.atelie.ecommerce.application.service.subscription.UserSubscriptionService;

import jakarta.validation.Valid;





/**
 * Controller para gestão de assinaturas do usuário autenticado.
 * Todos os endpoints requerem autenticação via @PreAuthorize.
 */
@RestController
@RequestMapping("/api/subscriptions")
@PreAuthorize("isAuthenticated()")
public class UserSubscriptionController {

    private final UserSubscriptionService subscriptionService;
    private final UserSubscriptionMapper subscriptionMapper;

    public UserSubscriptionController(UserSubscriptionService subscriptionService, UserSubscriptionMapper subscriptionMapper) {
        this.subscriptionService = subscriptionService;
        this.subscriptionMapper = subscriptionMapper;
    }

    @GetMapping("/my")
    public ResponseEntity<List<UserSubscriptionResponse>> getMySubscriptions(@AuthenticationPrincipal UserPrincipal principal) {
        UUID userId = UUID.fromString(principal.getId());
        return ResponseEntity.ok(subscriptionService.getUserSubscriptions(userId).stream()
                .map(subscriptionMapper::toResponse)
                .collect(Collectors.toList()));
    }

    @PostMapping
    public ResponseEntity<UserSubscriptionResponse> create(@AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody SubscriptionRequestDTO request) {
        UUID userId = UUID.fromString(principal.getId());
        
        var items = new java.util.ArrayList<com.atelie.ecommerce.domain.subscription.dto.SubscriptionRequest.SubscriptionItem>();
        if (request.items() != null) {
            for (var item : request.items()) {
                items.add(new com.atelie.ecommerce.domain.subscription.dto.SubscriptionRequest.SubscriptionItem(
                    item.productId(), item.quantity()));
            }
        }
        
        var domainRequest = com.atelie.ecommerce.domain.subscription.dto.SubscriptionRequest.create(
            request.planId(), request.frequency(), request.cardToken(), request.shippingAddressId(), request.useDynamicAddress(), items
        );
        
        return ResponseEntity.ok(subscriptionMapper.toResponse(subscriptionService.createSubscription(userId, domainRequest)));
    }

    @PatchMapping("/{id}/status")
    public ResponseEntity<UserSubscriptionResponse> updateStatus(@AuthenticationPrincipal UserPrincipal principal, @PathVariable UUID id, @RequestParam String status) {
        UUID userId = UUID.fromString(principal.getId());
        boolean isAdmin = principal.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
        return ResponseEntity.ok(subscriptionMapper.toResponse(subscriptionService.updateStatus(userId, id, status, isAdmin)));
    }


}
