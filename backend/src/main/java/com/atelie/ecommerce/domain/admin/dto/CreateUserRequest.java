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
) {
    public static CreateUserRequest fromApiRequest(com.atelie.ecommerce.api.admin.dto.CreateUserDTO api) {
        return new CreateUserRequest(
            api.getName(),
            api.getEmail(),
            api.getPassword(),
            api.getRole(),
            api.getCellphone(),
            api.getBirthDate(),
            api.getGender()
        );
    }
}