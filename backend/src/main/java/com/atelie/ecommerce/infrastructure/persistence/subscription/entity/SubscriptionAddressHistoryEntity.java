package com.atelie.ecommerce.infrastructure.persistence.subscription.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "subscription_address_history")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SubscriptionAddressHistoryEntity {

    @Id
    private UUID id;

    @Column(name = "subscription_id", nullable = false)
    private UUID subscriptionId;

    @Column(name = "address_id", nullable = false)
    private UUID addressId;

    @Column(name = "cep", nullable = false)
    private String cep;

    @Column(name = "street")
    private String street;

    @Column(name = "city")
    private String city;

    @Column(name = "state")
    private String state;

    @Column(name = "used_at", nullable = false)
    private LocalDateTime usedAt;

    @Column(name = "is_current")
    private Boolean isCurrent;

    @PrePersist
    protected void onCreate() {
        if (id == null)
            id = UUID.randomUUID();
        if (usedAt == null)
            usedAt = LocalDateTime.now();
    }
}