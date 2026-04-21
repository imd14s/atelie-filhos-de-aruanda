package com.atelie.ecommerce.application.dto.admin;

import lombok.Builder;
import lombok.Getter;



/**
 * DTO para representação básica de usuários administrativos na listagem.
 * Concentra dados essenciais para o Dashboard Admin.
 */
@Getter
@Builder
public class StaffUserResponse {
    private final String id;
    private final String name;
    private final String email;
    private final String role;
}
