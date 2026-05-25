package com.atelie.ecommerce.infrastructure.persistence.payment.entity;

import java.time.LocalDateTime;
import java.util.UUID;

import jakarta.persistence.*;

/**
 * JPA entity that tracks credit cards saved exclusively through the Ateliê system.
 * Filters out cards inherited from other Mercado Pago integrations sharing the
 * same customer record.
 */
@Entity
@Table(name = "saved_cards", indexes = {
    @Index(name = "idx_saved_cards_user", columnList = "user_id"),
    @Index(name = "idx_saved_cards_user_gateway", columnList = "user_id, gateway_card_id", unique = true)
})
public class SavedCardEntity {

    public static class SavedCardEntityBuilder {
        private UUID id;
        private UUID userId;
        private String gatewayCardId;
        private String lastFourDigits;
        private String paymentMethodId;
        private String issuerName;
        private Integer expirationMonth;
        private Integer expirationYear;
        private LocalDateTime createdAt;
        private LocalDateTime updatedAt;

        public SavedCardEntityBuilder id(UUID id) { this.id = id; return this; }
        public SavedCardEntityBuilder userId(UUID userId) { this.userId = userId; return this; }
        public SavedCardEntityBuilder gatewayCardId(String gatewayCardId) { this.gatewayCardId = gatewayCardId; return this; }
        public SavedCardEntityBuilder lastFourDigits(String lastFourDigits) { this.lastFourDigits = lastFourDigits; return this; }
        public SavedCardEntityBuilder paymentMethodId(String paymentMethodId) { this.paymentMethodId = paymentMethodId; return this; }
        public SavedCardEntityBuilder issuerName(String issuerName) { this.issuerName = issuerName; return this; }
        public SavedCardEntityBuilder expirationMonth(Integer expirationMonth) { this.expirationMonth = expirationMonth; return this; }
        public SavedCardEntityBuilder expirationYear(Integer expirationYear) { this.expirationYear = expirationYear; return this; }
        public SavedCardEntityBuilder createdAt(LocalDateTime createdAt) { this.createdAt = createdAt; return this; }
        public SavedCardEntityBuilder updatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; return this; }

        public SavedCardEntity build() {
            SavedCardEntity entity = new SavedCardEntity();
            entity.setId(id);
            entity.setUserId(userId);
            entity.setGatewayCardId(gatewayCardId);
            entity.setLastFourDigits(lastFourDigits);
            entity.setPaymentMethodId(paymentMethodId);
            entity.setIssuerName(issuerName);
            entity.setExpirationMonth(expirationMonth);
            entity.setExpirationYear(expirationYear);
            entity.setCreatedAt(createdAt);
            entity.setUpdatedAt(updatedAt);
            return entity;
        }
    }

    public static SavedCardEntityBuilder builder() {
        return new SavedCardEntityBuilder();
    }

    @Id
    @Column(name = "id")
    private UUID id;

    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Column(name = "gateway_card_id", nullable = false, length = 100)
    private String gatewayCardId;

    @Column(name = "last_four_digits", length = 4)
    private String lastFourDigits;

    @Column(name = "payment_method_id", length = 50)
    private String paymentMethodId;

    @Column(name = "issuer_name", length = 255)
    private String issuerName;

    @Column(name = "expiration_month")
    private Integer expirationMonth;

    @Column(name = "expiration_year")
    private Integer expirationYear;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    public SavedCardEntity() {}

    @PrePersist
    protected void onCreate() {
        if (id == null) id = UUID.randomUUID();
        if (createdAt == null) createdAt = LocalDateTime.now();
        if (updatedAt == null) updatedAt = LocalDateTime.now();
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    public UUID getUserId() { return userId; }
    public void setUserId(UUID userId) { this.userId = userId; }
    public String getGatewayCardId() { return gatewayCardId; }
    public void setGatewayCardId(String gatewayCardId) { this.gatewayCardId = gatewayCardId; }
    public String getLastFourDigits() { return lastFourDigits; }
    public void setLastFourDigits(String lastFourDigits) { this.lastFourDigits = lastFourDigits; }
    public String getPaymentMethodId() { return paymentMethodId; }
    public void setPaymentMethodId(String paymentMethodId) { this.paymentMethodId = paymentMethodId; }
    public String getIssuerName() { return issuerName; }
    public void setIssuerName(String issuerName) { this.issuerName = issuerName; }
    public Integer getExpirationMonth() { return expirationMonth; }
    public void setExpirationMonth(Integer expirationMonth) { this.expirationMonth = expirationMonth; }
    public Integer getExpirationYear() { return expirationYear; }
    public void setExpirationYear(Integer expirationYear) { this.expirationYear = expirationYear; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}
