package com.atelie.ecommerce.api.subscription;

import com.atelie.ecommerce.api.subscription.dto.SubscriptionRequestDTO;
import com.atelie.ecommerce.application.service.subscription.UserSubscriptionService;
import com.atelie.ecommerce.infrastructure.persistence.subscription.entity.SubscriptionEntity;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

import com.atelie.ecommerce.api.subscription.dto.UserSubscriptionResponse;
import com.atelie.ecommerce.infrastructure.persistence.auth.JpaUserRepository;
import com.atelie.ecommerce.infrastructure.persistence.auth.entity.UserEntity;
import com.atelie.ecommerce.api.common.exception.NotFoundException;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;

@RestController
@RequestMapping("/api/subscriptions")
public class UserSubscriptionController {

    private static final Logger log = LoggerFactory.getLogger(UserSubscriptionController.class);

    private final UserSubscriptionService subscriptionService;
    private final JpaUserRepository userRepository;

    public UserSubscriptionController(UserSubscriptionService subscriptionService, JpaUserRepository userRepository) {
        this.subscriptionService = subscriptionService;
        this.userRepository = userRepository;
    }

    private UserEntity getAuthorizedUser(UserDetails userDetails) {
        return userRepository.findByEmail(userDetails.getUsername())
                .orElseThrow(() -> new NotFoundException("Usuário não encontrado"));
    }

    @GetMapping("/my")
    public ResponseEntity<List<UserSubscriptionResponse>> getMySubscriptions(@AuthenticationPrincipal UserDetails userDetails) {
        UserEntity user = getAuthorizedUser(userDetails);
        return ResponseEntity.ok(subscriptionService.getUserSubscriptions(user.getId()).stream()
                .map(this::toResponse)
                .collect(Collectors.toList()));
    }

    @PostMapping
    public ResponseEntity<UserSubscriptionResponse> create(@AuthenticationPrincipal UserDetails userDetails,
            @RequestBody SubscriptionRequestDTO request) {
        UserEntity user = getAuthorizedUser(userDetails);
        return ResponseEntity.ok(toResponse(subscriptionService.createSubscription(user.getId(), request)));
    }

    @PatchMapping("/{id}/status")
    public ResponseEntity<UserSubscriptionResponse> updateStatus(@AuthenticationPrincipal UserDetails userDetails, @PathVariable UUID id, @RequestParam String status) {
        UserEntity user = getAuthorizedUser(userDetails);
        return ResponseEntity.ok(toResponse(subscriptionService.updateStatus(user.getId(), id, status, userDetails.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN")))));
    }

    private UserSubscriptionResponse toResponse(SubscriptionEntity entity) {
        return UserSubscriptionResponse.builder()
                .id(entity.getId())
                .planId(entity.getPlan() != null ? entity.getPlan().getId() : null)
                .planName(entity.getPlanName())
                .frequency(entity.getFrequency())
                .status(entity.getStatus())
                .totalPrice(entity.getTotalPrice())
                .nextBillingAt(entity.getNextBillingAt())
                .lastBillingAt(entity.getLastBillingAt())
                .createdAt(entity.getCreatedAt())
                .updatedAt(entity.getUpdatedAt())
                .items(entity.getItems() != null ? entity.getItems().stream().map(item -> 
                    com.atelie.ecommerce.api.subscription.dto.UserSubscriptionItemResponse.builder()
                        .id(item.getId())
                        .productId(item.getProduct() != null ? item.getProduct().getId() : null)
                        .productVariantId(item.getVariant() != null ? item.getVariant().getId() : null)
                        .productName(item.getProduct() != null ? item.getProduct().getName() : null)
                        .quantity(item.getQuantity())
                        .unitPrice(item.getUnitPrice())
                        .build()
                ).collect(Collectors.toList()) : java.util.Collections.emptyList())
                .build();
    }
}
