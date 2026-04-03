package com.atelie.ecommerce.api.settings.dto;

import jakarta.validation.constraints.NotNull;

/**
 * DTO para representar o novo estado de ativação de um recurso.
 */
public record ToggleStatusRequest(
    @NotNull(message = "O campo enabled deve ser informado")
    Boolean enabled
) {}
