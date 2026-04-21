package com.atelie.ecommerce.infrastructure.persistence.marketing.entity;

import java.time.LocalDateTime;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "email_signatures")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class EmailSignatureEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false)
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

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
    }
}
