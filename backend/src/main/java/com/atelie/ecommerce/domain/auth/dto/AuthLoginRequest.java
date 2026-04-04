package com.atelie.ecommerce.domain.auth.dto;

public record AuthLoginRequest(
    String email,
    String password
) {
    public static AuthLoginRequest fromApiRequest(com.atelie.ecommerce.api.auth.dto.LoginRequest api) {
        return new AuthLoginRequest(api.getEmail(), api.getPassword());
    }
}