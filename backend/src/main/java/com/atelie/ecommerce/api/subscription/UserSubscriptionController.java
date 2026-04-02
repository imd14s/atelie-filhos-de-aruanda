package com.atelie.ecommerce.api.subscription;

import com.atelie.ecommerce.api.subscription.dto.SubscriptionRequestDTO;
import com.atelie.ecommerce.application.service.subscription.UserSubscriptionService;
import com.atelie.ecommerce.infrastructure.persistence.subscription.entity.SubscriptionEntity;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.security.core.Authentication;

import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

import com.atelie.ecommerce.api.subscription.dto.UserSubscriptionResponse;

@RestController
@RequestMapping("/api/subscriptions")
public class UserSubscriptionController {

    private final UserSubscriptionService subscriptionService;
    private final com.atelie.ecommerce.api.subscription.mapper.UserSubscriptionMapper subscriptionMapper;

    public UserSubscriptionController(UserSubscriptionService subscriptionService, com.atelie.ecommerce.api.subscription.mapper.UserSubscriptionMapper subscriptionMapper) {
        this.subscriptionService = subscriptionService;
        this.subscriptionMapper = subscriptionMapper;
    }

    @GetMapping("/my")
    public ResponseEntity<List<UserSubscriptionResponse>> getMySubscriptions(Authentication authentication) {
        UUID userId = getAuthenticatedUserId(authentication);
        return ResponseEntity.ok(subscriptionService.getUserSubscriptions(userId).stream()
                .map(subscriptionMapper::toResponse)
                .collect(Collectors.toList()));
    }

    @PostMapping
    public ResponseEntity<UserSubscriptionResponse> create(Authentication authentication,
            @RequestBody SubscriptionRequestDTO request) {
        UUID userId = getAuthenticatedUserId(authentication);
        return ResponseEntity.ok(subscriptionMapper.toResponse(subscriptionService.createSubscription(userId, request)));
    }

    @PatchMapping("/{id}/status")
    public ResponseEntity<UserSubscriptionResponse> updateStatus(Authentication authentication, @PathVariable UUID id, @RequestParam String status) {
        UUID userId = getAuthenticatedUserId(authentication);
        boolean isAdmin = authentication.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
        return ResponseEntity.ok(subscriptionMapper.toResponse(subscriptionService.updateStatus(userId, id, status, isAdmin)));
    }

    private UUID getAuthenticatedUserId(Authentication authentication) {
        if (authentication == null || !(authentication.getPrincipal() instanceof com.atelie.ecommerce.infrastructure.security.UserPrincipal)) {
            throw new org.springframework.security.access.AccessDeniedException("Autenticação necessária.");
        }
        com.atelie.ecommerce.infrastructure.security.UserPrincipal principal = (com.atelie.ecommerce.infrastructure.security.UserPrincipal) authentication.getPrincipal();
        return UUID.fromString(principal.getId());
    }

}
