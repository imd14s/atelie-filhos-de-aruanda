package com.atelie.ecommerce.domain.marketing.model;

import java.time.LocalDateTime;
import java.util.UUID;

public class EmailSignature {

    private UUID id;
    private String name;
    private String ownerName;
    private String role;
    private String email;
    private String whatsapp;
    private String logoUrl;
    private String storeName;
    private String storeUrl;
    private String motto;
    private LocalDateTime createdAt;

    public EmailSignature() {}

    public EmailSignature(UUID id, String name, String ownerName, String role, String email, String whatsapp,
            String logoUrl, String storeName, String storeUrl, String motto, LocalDateTime createdAt) {
        this.id = id;
        this.name = name;
        this.ownerName = ownerName;
        this.role = role;
        this.email = email;
        this.whatsapp = whatsapp;
        this.logoUrl = logoUrl;
        this.storeName = storeName;
        this.storeUrl = storeUrl;
        this.motto = motto;
        this.createdAt = createdAt;
    }

    public String getTitle() { return name; }
    public void setTitle(String title) { this.name = title; }
    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getOwnerName() { return ownerName; }
    public void setOwnerName(String ownerName) { this.ownerName = ownerName; }
    public String getRole() { return role; }
    public void setRole(String role) { this.role = role; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getWhatsapp() { return whatsapp; }
    public void setWhatsapp(String whatsapp) { this.whatsapp = whatsapp; }
    public String getLogoUrl() { return logoUrl; }
    public void setLogoUrl(String logoUrl) { this.logoUrl = logoUrl; }
    public String getStoreName() { return storeName; }
    public void setStoreName(String storeName) { this.storeName = storeName; }
    public String getStoreUrl() { return storeUrl; }
    public void setStoreUrl(String storeUrl) { this.storeUrl = storeUrl; }
    public String getMotto() { return motto; }
    public void setMotto(String motto) { this.motto = motto; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public static EmailSignatureBuilder builder() { return new EmailSignatureBuilder(); }

    public static class EmailSignatureBuilder {
        private UUID id;
        private String name;
        private String ownerName;
        private String role;
        private String email;
        private String whatsapp;
        private String logoUrl;
        private String storeName;
        private String storeUrl;
        private String motto;
        private LocalDateTime createdAt;

        public EmailSignatureBuilder id(UUID id) { this.id = id; return this; }
        public EmailSignatureBuilder name(String name) { this.name = name; return this; }
        public EmailSignatureBuilder title(String title) { this.name = title; return this; }
        public EmailSignatureBuilder ownerName(String ownerName) { this.ownerName = ownerName; return this; }
        public EmailSignatureBuilder role(String role) { this.role = role; return this; }
        public EmailSignatureBuilder email(String email) { this.email = email; return this; }
        public EmailSignatureBuilder whatsapp(String whatsapp) { this.whatsapp = whatsapp; return this; }
        public EmailSignatureBuilder logoUrl(String logoUrl) { this.logoUrl = logoUrl; return this; }
        public EmailSignatureBuilder storeName(String storeName) { this.storeName = storeName; return this; }
        public EmailSignatureBuilder storeUrl(String storeUrl) { this.storeUrl = storeUrl; return this; }
        public EmailSignatureBuilder motto(String motto) { this.motto = motto; return this; }
        public EmailSignatureBuilder createdAt(LocalDateTime createdAt) { this.createdAt = createdAt; return this; }

        public EmailSignature build() {
            return new EmailSignature(id, name, ownerName, role, email, whatsapp, logoUrl, storeName, storeUrl, motto, createdAt);
        }
    }
}
