package com.atelie.ecommerce.domain.auth.dto;

public record AuthRegisterRequest(
    String name,
    String email,
    String password,
    String cellphone
) {
    public static AuthRegisterRequest fromApiRequest(com.atelie.ecommerce.api.auth.dto.RegisterRequest api) {
        return new AuthRegisterRequest(
            api.getName(),
            api.getEmail(),
            api.getPassword(),
            api.getCellphone()
        );
    }
}