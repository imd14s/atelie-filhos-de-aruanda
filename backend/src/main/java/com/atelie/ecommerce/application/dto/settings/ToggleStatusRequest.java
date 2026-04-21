package com.atelie.ecommerce.application.dto.settings;

import jakarta.validation.constraints.NotNull;



/**
 * DTO para representar o novo estado de ativação de um recurso.
 */
public record ToggleStatusRequest(
    @NotNull(message = "O campo enabled deve ser informado")
    Boolean enabled
) {}
