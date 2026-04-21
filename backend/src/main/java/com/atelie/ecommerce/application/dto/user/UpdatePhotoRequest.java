package com.atelie.ecommerce.application.dto.user;

import jakarta.validation.constraints.NotBlank;



/**
 * DTO para representar a atualização da foto de perfil do usuário.
 */
public record UpdatePhotoRequest(
    @NotBlank(message = "A URL da foto não pode estar vazia")
    String photoUrl
) {}
