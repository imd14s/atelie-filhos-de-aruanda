package com.atelie.ecommerce.infrastructure.persistence.affiliate.entity;

import java.time.LocalDateTime;
import java.util.UUID;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

@Entity
@Table(name = "affiliate_support_messages")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AffiliateSupportMessageEntity {

    @Id
    @Column(name = "id")
    private UUID messageId;

	@Column(name = "affiliate_id", nullable = false)
	private UUID affiliateId;

	@Column(nullable = false, columnDefinition = "TEXT")
	private String message;

	@Column(columnDefinition = "TEXT")
	private String response;

	@Column(nullable = false)
	private String status;

	@Column(name = "responded_at")
	private LocalDateTime respondedAt;

	@Column(name = "created_at", nullable = false)
	private LocalDateTime createdAt;

	@Column(name = "updated_at", nullable = false)
	private LocalDateTime updatedAt;

	@PrePersist
	protected void onCreate() {
		if (createdAt == null)
			createdAt = LocalDateTime.now();
		if (updatedAt == null)
			updatedAt = LocalDateTime.now();
	}

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }

    // Compatibility getters/setters
    public UUID getId() {
        return messageId;
    }

    public void setId(UUID messageId) {
        this.messageId = messageId;
    }
}
