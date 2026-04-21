package com.atelie.ecommerce.application.dto.admin;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;



public record AdminUserResponse(
    UUID id,
    String name,
    String email,
    String role,
    Boolean active,
    LocalDate birthDate,
    String gender,
    String cellphone,
    LocalDateTime createdAt,
    LocalDateTime updatedAt,
    Boolean subscribedNewsletter
) {}
