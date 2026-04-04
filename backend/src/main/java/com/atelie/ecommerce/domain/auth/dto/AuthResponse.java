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

    public com.atelie.ecommerce.api.auth.dto.LoginResponse toApiResponse() {
        var response = new com.atelie.ecommerce.api.auth.dto.LoginResponse();
        response.setToken(token);
        response.setId(id);
        response.setName(name);
        response.setEmail(email);
        response.setRole(role);
        response.setEmailVerified(emailVerified);
        response.setPhotoUrl(photoUrl);
        response.setGoogleId(googleId);
        response.setSubscribedNewsletter(subscribedNewsletter);
        response.setCellphone(cellphone);
        response.setDocument(document);
        response.setDocumentType(documentType);
        response.setBirthDate(birthDate);
        response.setGender(gender);
        return response;
    }
}