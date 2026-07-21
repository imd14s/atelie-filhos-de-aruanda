package com.atelie.ecommerce.infrastructure.persistence.shipping.entity;

import java.time.OffsetDateTime;
import java.util.UUID;

import jakarta.persistence.*;

@Entity
@Table(name = "shipping_quotes", indexes = {
    @Index(name = "idx_shipping_quotes_id", columnList = "id"),
    @Index(name = "idx_shipping_quotes_expires_at", columnList = "expires_at")
})
public class ShippingQuoteEntity {

    @Id
    @Column(name = "id")
    private UUID id;

    @Column(name = "zip_code", length = 9, nullable = false)
    private String zipCode;

    @Column(name = "items_hash", length = 64, nullable = false)
    private String itemsHash;

    @Column(name = "response", columnDefinition = "jsonb", nullable = false)
    private String response;

    @Column(name = "eligible", nullable = false)
    private boolean eligible;

    @Column(name = "created_at", nullable = false)
    private OffsetDateTime createdAt;

    @Column(name = "expires_at", nullable = false)
    private OffsetDateTime expiresAt;

    public ShippingQuoteEntity() {}

    @PrePersist
    protected void onCreate() {
        if (id == null) id = UUID.randomUUID();
        if (createdAt == null) createdAt = OffsetDateTime.now();
    }

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    public String getZipCode() { return zipCode; }
    public void setZipCode(String zipCode) { this.zipCode = zipCode; }
    public String getItemsHash() { return itemsHash; }
    public void setItemsHash(String itemsHash) { this.itemsHash = itemsHash; }
    public String getResponse() { return response; }
    public void setResponse(String response) { this.response = response; }
    public boolean isEligible() { return eligible; }
    public void setEligible(boolean eligible) { this.eligible = eligible; }
    public OffsetDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(OffsetDateTime createdAt) { this.createdAt = createdAt; }
    public OffsetDateTime getExpiresAt() { return expiresAt; }
    public void setExpiresAt(OffsetDateTime expiresAt) { this.expiresAt = expiresAt; }
}
