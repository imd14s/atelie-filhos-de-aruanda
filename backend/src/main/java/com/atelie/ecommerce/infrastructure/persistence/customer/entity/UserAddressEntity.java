package com.atelie.ecommerce.infrastructure.persistence.customer.entity;

import java.time.LocalDateTime;
import java.util.UUID;

import lombok.*;

import jakarta.persistence.*;

import com.atelie.ecommerce.infrastructure.persistence.auth.entity.UserEntity;

@Entity
@Table(name = "user_addresses")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserAddressEntity {

    @Id
    @Column(name = "id", updatable = false)
    private UUID addressId;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "user_id", nullable = false, updatable = false)
	private UserEntity user;

	@Column(nullable = false)
	private String label;

	@Column(nullable = false)
	private String street;

	@Column(nullable = false)
	private String number;

	private String complement;

	@Column(nullable = false)
	private String neighborhood;

	@Column(nullable = false)
	private String city;

	@Column(nullable = false, length = 2)
	private String state;

	@Column(name = "zip_code", nullable = false, length = 10)
	private String zipCode;

	@Builder.Default
	@Column(name = "is_default")
	private Boolean isDefault = false;

	@Column(name = "created_at", nullable = false, updatable = false)
	private LocalDateTime createdAt;

	@Column(name = "updated_at")
	private LocalDateTime updatedAt;

    @PrePersist
    protected void onCreate() {
        if (addressId == null)
            addressId = UUID.randomUUID();
        createdAt = LocalDateTime.now();
        updatedAt = LocalDateTime.now();
        if (isDefault == null)
            isDefault = false;
        if (label == null || label.isBlank())
            label = "Principal";
        if (neighborhood == null || neighborhood.isBlank())
            neighborhood = "Centro";
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }

    // Compatibility getters/setters
    public UUID getId() {
        return addressId;
    }

    public void setId(UUID addressId) {
        this.addressId = addressId;
    }
}
