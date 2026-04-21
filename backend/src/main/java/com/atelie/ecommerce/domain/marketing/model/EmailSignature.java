package com.atelie.ecommerce.domain.marketing.model;

import java.time.LocalDateTime;
import java.util.UUID;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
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
}
