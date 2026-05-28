package com.atelie.ecommerce.domain.subscription.service;

import java.util.UUID;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;

import com.atelie.ecommerce.domain.subscription.gateway.SubscriptionGateway;

@Service
@RequiredArgsConstructor
public class SubscriptionValidationService {

	private final SubscriptionGateway subscriptionGateway;

  public boolean hasActiveSubscription(UUID userId) {
    return subscriptionGateway.findByUserId(userId).stream()
        .anyMatch(userSubscription -> "ACTIVE".equalsIgnoreCase(userSubscription.getStatus()));
	}
}
