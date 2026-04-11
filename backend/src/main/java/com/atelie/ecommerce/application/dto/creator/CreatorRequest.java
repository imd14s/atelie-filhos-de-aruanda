package com.atelie.ecommerce.application.dto.creator;

import java.util.UUID;

/**
 * DTO para solicitação de criação de creator.
 * Utilizado quando um customer solicita virar creator.
 */
public record CreatorRequest(
    UUID userId,
    String name,
    String email
) {}
