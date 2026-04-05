package com.atelie.ecommerce.domain.admin.dto;

import java.time.LocalDate;

public record AdminUserUpdateRequest(
    String name,
    String email,
    String role,
    Boolean active,
    LocalDate birthDate,
    String gender,
    String cellphone
) {}