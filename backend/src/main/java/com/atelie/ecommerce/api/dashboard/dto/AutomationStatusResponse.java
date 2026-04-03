package com.atelie.ecommerce.api.dashboard.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * DTO para o status de ativação da automação (n8n).
 * Padrão imutável e tipado para integração com o dashboard.
 */
@Getter
@AllArgsConstructor
@NoArgsConstructor
public class AutomationStatusResponse {
    private boolean enabled;
}
