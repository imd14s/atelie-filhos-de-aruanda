package com.atelie.ecommerce.infrastructure.persistence.marketing.entity;

import java.time.LocalDateTime;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

@Entity
@Table(name = "email_signatures")
public class EmailSignatureEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id")
    private UUID signatureId;

    @Column(name = "title", nullable = false)
    private String name; // Nome interno para identificação

    @Column(name = "owner_name")
    private String ownerName;

    private String role;

    @Column(name = "store_name")
    private String storeName;

    private String whatsapp;

    private String email;

    @Column(name = "store_url")
    private String storeUrl;

    @Column(name = "logo_url", columnDefinition = "TEXT")
    private String logoUrl;

    private String motto;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    public EmailSignatureEntity() {}

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }

    public UUID getSignatureId() { return signatureId; }
    public void setSignatureId(UUID signatureId) { this.signatureId = signatureId; }
    public UUID getId() { return signatureId; }
    public void setId(UUID signatureId) { this.signatureId = signatureId; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getOwnerName() { return ownerName; }
    public void setOwnerName(String ownerName) { this.ownerName = ownerName; }
    public String getRole() { return role; }
    public void setRole(String role) { this.role = role; }
    public String getStoreName() { return storeName; }
    public void setStoreName(String storeName) { this.storeName = storeName; }
    public String getWhatsapp() { return whatsapp; }
    public void setWhatsapp(String whatsapp) { this.whatsapp = whatsapp; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getStoreUrl() { return storeUrl; }
    public void setStoreUrl(String storeUrl) { this.storeUrl = storeUrl; }
    public String getLogoUrl() { return logoUrl; }
    public void setLogoUrl(String logoUrl) { this.logoUrl = logoUrl; }
    public String getMotto() { return motto; }
    public void setMotto(String motto) { this.motto = motto; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }

    public static EmailSignatureEntityBuilder builder() { return new EmailSignatureEntityBuilder(); }

    public static class EmailSignatureEntityBuilder {
        private UUID signatureId;
        private String name;
        private String ownerName;
        private String role;
        private String storeName;
        private String whatsapp;
        private String email;
        private String storeUrl;
        private String logoUrl;
        private String motto;

        public EmailSignatureEntityBuilder signatureId(UUID signatureId) { this.signatureId = signatureId; return this; }
        public EmailSignatureEntityBuilder id(UUID signatureId) { this.signatureId = signatureId; return this; }
        public EmailSignatureEntityBuilder name(String name) { this.name = name; return this; }
        public EmailSignatureEntityBuilder ownerName(String ownerName) { this.ownerName = ownerName; return this; }
        public EmailSignatureEntityBuilder role(String role) { this.role = role; return this; }
        public EmailSignatureEntityBuilder storeName(String storeName) { this.storeName = storeName; return this; }
        public EmailSignatureEntityBuilder whatsapp(String whatsapp) { this.whatsapp = whatsapp; return this; }
        public EmailSignatureEntityBuilder email(String email) { this.email = email; return this; }
        public EmailSignatureEntityBuilder storeUrl(String storeUrl) { this.storeUrl = storeUrl; return this; }
        public EmailSignatureEntityBuilder logoUrl(String logoUrl) { this.logoUrl = logoUrl; return this; }
        public EmailSignatureEntityBuilder motto(String motto) { this.motto = motto; return this; }

        public EmailSignatureEntity build() {
            EmailSignatureEntity entity = new EmailSignatureEntity();
            entity.setSignatureId(signatureId);
            entity.setName(name);
            entity.setOwnerName(ownerName);
            entity.setRole(role);
            entity.setStoreName(storeName);
            entity.setWhatsapp(whatsapp);
            entity.setEmail(email);
            entity.setStoreUrl(storeUrl);
            entity.setLogoUrl(logoUrl);
            entity.setMotto(motto);
            return entity;
        }
    }
}
