package com.atelie.ecommerce.domain.user.dto;

public record ChangePasswordRequest(
    String currentPassword,
    String newPassword,
    String confirmPassword
) {
    public static ChangePasswordRequest fromApiRequest(com.atelie.ecommerce.api.user.dto.ChangePasswordRequest request) {
        var api = (com.atelie.ecommerce.api.user.dto.ChangePasswordRequest) request;
        return new ChangePasswordRequest(
            ((com.atelie.ecommerce.api.user.dto.ChangePasswordRequest)request).getCurrentPassword(), 
            ((com.atelie.ecommerce.api.user.dto.ChangePasswordRequest)request).getNewPassword(), 
            ((com.atelie.ecommerce.api.user.dto.ChangePasswordRequest)request).getConfirmPassword()
        );
    }
}