package com.atelie.ecommerce.infrastructure.persistence.subscription.entity;

import java.time.LocalDateTime;
import java.util.UUID;

import lombok.*;

import jakarta.persistence.*;

@Entity
@Table(name = "subscription_address_history")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SubscriptionAddressHistoryEntity {

    @Id
    @Column(name = "id")
    private UUID addressHistoryId;

    @Column(name = "subscription_id", nullable = false)
    private UUID subscriptionId;

	@Column(name = "address_id", nullable = false)
	private UUID addressId;

	@Column(name = "cep", nullable = false)
	private String postalCode;

	@Column(name = "street")
	private String street;

	@Column(name = "city")
	private String city;

	@Column(name = "state")
    private String state;

    // Compatibility getters/setters for legacy field name 'cep'
    public String getCep() {
        return postalCode;
    }

    public void setCep(String postalCode) {
        this.postalCode = postalCode;
    }


	@Column(name = "used_at", nullable = false)
	private LocalDateTime usedAt;

	@Column(name = "is_current")
	private Boolean isCurrent;

    @PrePersist
    protected void onCreate() {
        if (addressHistoryId == null)
            addressHistoryId = UUID.randomUUID();
		if (usedAt == null)
			usedAt = LocalDateTime.now();
	}
}
