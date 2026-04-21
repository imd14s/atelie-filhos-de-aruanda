package com.atelie.ecommerce.application.dto.marketing;

import java.time.LocalDateTime;
import java.util.UUID;

import com.atelie.ecommerce.domain.marketing.model.EmailSignature;



public record EmailSignatureResponse(
    UUID id,
    String name,
    String ownerName,
    String role,
    String email,
    String whatsapp,
    String logoUrl,
    String storeName,
    String storeUrl,
    String motto,
    LocalDateTime createdAt
) {
    public static EmailSignatureResponse fromDomain(EmailSignature domain) {
        return new EmailSignatureResponse(
            domain.getId(),
            domain.getName(),
            domain.getOwnerName(),
            domain.getRole(),
            domain.getEmail(),
            domain.getWhatsapp(),
            domain.getLogoUrl(),
            domain.getStoreName(),
            domain.getStoreUrl(),
            domain.getMotto(),
            domain.getCreatedAt()
        );
    }
}
