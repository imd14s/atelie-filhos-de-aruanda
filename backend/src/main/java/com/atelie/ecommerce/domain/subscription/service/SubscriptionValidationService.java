package com.atelie.ecommerce.domain.subscription.service;

import com.atelie.ecommerce.domain.subscription.gateway.SubscriptionGateway;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class SubscriptionValidationService {

    private final SubscriptionGateway subscriptionGateway;

    public boolean hasActiveSubscription(UUID userId) {
        return subscriptionGateway.findByUserId(userId).stream()
                .anyMatch(sub -> "ACTIVE".equalsIgnoreCase(sub.getStatus()));
    }
}