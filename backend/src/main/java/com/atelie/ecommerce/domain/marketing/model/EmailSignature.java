package com.atelie.ecommerce.domain.marketing.model;

import lombok.*;
import java.time.LocalDateTime;
import java.util.UUID;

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
