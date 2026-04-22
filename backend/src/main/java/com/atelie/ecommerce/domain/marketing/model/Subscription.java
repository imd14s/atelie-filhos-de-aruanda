package com.atelie.ecommerce.domain.marketing.model;


import java.time.LocalDateTime;
import java.util.UUID;
import lombok.*;
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Subscription {
    private UUID id;
    private UUID userId;
    private String planName;
    private SubscriptionStatus status;
    private SubscriptionFrequency frequency;
    private LocalDateTime nextBillingAt;
    private LocalDateTime createdAt;

    public enum SubscriptionStatus {
        ACTIVE, PAUSED, CANCELLED, EXPIRED
    }

    public enum SubscriptionFrequency {
        WEEKLY, MONTHLY
    }
}
