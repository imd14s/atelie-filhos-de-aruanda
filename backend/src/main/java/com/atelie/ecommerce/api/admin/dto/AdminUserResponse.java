package com.atelie.ecommerce.api.admin.dto;

import com.atelie.ecommerce.domain.auth.model.User;
import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.UUID;

@Data
@Builder
public class AdminUserResponse {
    private UUID id;
    private String name;
    private String email;
    private String role;
    private Boolean active;
    private java.time.LocalDate birthDate;
    private String gender;
    private String cellphone;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private Boolean subscribedNewsletter;
    
    public static AdminUserResponse fromDomain(User user) {
        if (user == null) return null;
        return AdminUserResponse.builder()
                .id(user.getId())
                .name(user.getName())
                .email(user.getEmail())
                .role(user.getRole() != null ? user.getRole().name() : null)
                .active(user.getActive())
                .birthDate(user.getBirthDate())
                .gender(user.getGender())
                .cellphone(user.getCellphone())
                .createdAt(user.getCreatedAt())
                .updatedAt(user.getUpdatedAt())
                .subscribedNewsletter(Boolean.TRUE.equals(user.getSubscribedNewsletter()))
                .build();
    }

    public static AdminUserResponse fromEntity(com.atelie.ecommerce.infrastructure.persistence.auth.entity.UserEntity user) {
        if (user == null) return null;
        return AdminUserResponse.builder()
                .id(user.getId())
                .name(user.getName())
                .email(user.getEmail())
                .role(user.getRole())
                .active(user.getActive())
                .birthDate(user.getBirthDate())
                .gender(user.getGender())
                .cellphone(user.getCellphone())
                .createdAt(user.getCreatedAt())
                .updatedAt(user.getUpdatedAt())
                .subscribedNewsletter(Boolean.TRUE.equals(user.getSubscribedNewsletter()))
                .build();
    }
}
