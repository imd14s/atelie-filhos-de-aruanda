package com.atelie.ecommerce.domain.auth.dto;

import java.time.LocalDate;
import java.util.UUID;

public record AuthResponse(
    String token,
    UUID id,
    String name,
    String email,
    String role,
    boolean emailVerified,
    String photoUrl,
    String googleId,
    boolean subscribedNewsletter,
    String cellphone,
    String document,
    String documentType,
    LocalDate birthDate,
    String gender
) {
    public String getAccessToken() {
        return token;
    }

    public static AuthResponse fromToken(String token) {
        return new AuthResponse(token, null, null, null, null, false, null, null, false, null, null, null, null, null);
    }

    public record ApiData(
        String token,
        UUID id,
        String name,
        String email,
        String role,
        boolean emailVerified,
        String photoUrl,
        String googleId,
        boolean subscribedNewsletter,
        String cellphone,
        String document,
        String documentType,
        LocalDate birthDate,
        String gender
    ) {}

    public ApiData toApiData() {
        return new ApiData(
            token, id, name, email, role, emailVerified, photoUrl, googleId,
            subscribedNewsletter, cellphone, document, documentType, birthDate, gender
        );
    }
}