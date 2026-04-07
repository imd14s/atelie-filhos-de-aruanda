package com.atelie.ecommerce.domain.auth.dto;

public record GoogleUserInfo(
        String googleId,
        String email,
        String name,
        String picture,
        boolean emailVerified
) {
}
