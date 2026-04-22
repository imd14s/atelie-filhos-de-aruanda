package com.atelie.ecommerce.application.dto.admin;

import java.time.LocalDateTime;
import java.util.UUID;

import com.fasterxml.jackson.annotation.JsonProperty;

public record TenantSetupResponseDTO(@JsonProperty("id") UUID identifier, String name, String description, String address, String city,
String phone, String logoUrl, boolean setupComplete, LocalDateTime createdAt, LocalDateTime updatedAt) {
public static TenantSetupResponseDTO fromEntity(UUID identifier, String name, String description, String address,
String city, String phone, String logoUrl, boolean setupComplete, LocalDateTime createdAt,
LocalDateTime updatedAt) {
return new TenantSetupResponseDTO(identifier, name, description, address, city, phone, logoUrl, setupComplete,
createdAt, updatedAt);
}
}
