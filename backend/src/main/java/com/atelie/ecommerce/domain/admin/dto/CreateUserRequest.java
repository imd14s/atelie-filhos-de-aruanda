package com.atelie.ecommerce.domain.admin.dto;

import java.time.LocalDate;

public record CreateUserRequest(
    String name,
    String email,
    String password,
    String role,
    String cellphone,
    LocalDate birthDate,
    String gender
) {}