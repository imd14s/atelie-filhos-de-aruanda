package com.atelie.ecommerce.application.dto.admin;

import java.time.LocalDateTime;
import java.util.UUID;



public record TenantSetupResponseDTO(
    UUID id,
    String name,
    String description,
    String address,
    String city,
    String phone,
    String logoUrl,
    boolean setupComplete,
    LocalDateTime createdAt,
    LocalDateTime updatedAt
) {
    public static TenantSetupResponseDTO fromEntity(
            UUID id, String name, String description, String address, 
            String city, String phone, String logoUrl, boolean setupComplete,
            LocalDateTime createdAt, LocalDateTime updatedAt) {
        return new TenantSetupResponseDTO(
            id, name, description, address, city, phone, logoUrl, 
            setupComplete, createdAt, updatedAt
        );
    }
}