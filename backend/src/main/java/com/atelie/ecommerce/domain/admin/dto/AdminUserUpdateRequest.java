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
) {
    public static AdminUserUpdateRequest fromApiRequest(com.atelie.ecommerce.api.admin.dto.AdminUserUpdateRequest request) {
        com.atelie.ecommerce.api.admin.dto.AdminUserUpdateRequest api = request;
        return new AdminUserUpdateRequest(
            api.getName(),
            api.getEmail(),
            api.getRole(),
            api.getActive(),
            api.getBirthDate(),
            api.getGender(),
            api.getCellphone()
        );
    }
}