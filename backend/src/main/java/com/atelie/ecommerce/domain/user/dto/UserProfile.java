package com.atelie.ecommerce.domain.user.dto;


import java.time.LocalDate;
import java.util.UUID;
public record UserProfile(
    UUID id,
    String name,
    String email,
    String role,
    String photoUrl,
    String googleId,
    Boolean emailVerified,
    String cellphone,
    LocalDate birthDate,
    String gender,
    Boolean subscribedNewsletter
) {
    public static UserProfile fromDomain(com.atelie.ecommerce.domain.auth.model.User user) {
        return new UserProfile(
            user.getId(),
            user.getName(),
            user.getEmail(),
            user.getRole() != null ? user.getRole().name() : null,
            user.getPhotoUrl(),
            user.getGoogleId(),
            user.getEmailVerified(),
            user.getCellphone(),
            user.getBirthDate(),
            user.getGender(),
            user.getSubscribedNewsletter()
        );
    }

    public record ApiData(
        UUID id,
        String name,
        String email,
        String role,
        String photoUrl,
        String googleId,
        Boolean emailVerified,
        String cellphone,
        LocalDate birthDate,
        String gender,
        Boolean subscribedNewsletter
    ) {}

    public ApiData toApiData() {
        return new ApiData(
            id, name, email, role, photoUrl, googleId, emailVerified, cellphone, birthDate, gender, subscribedNewsletter
        );
    }
}