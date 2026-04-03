package com.atelie.ecommerce.api.config.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

/**
 * DTO para criação ou atualização de configurações de IA.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AiConfigRequest {
    private UUID id;
    private String nomeIa;
    private String apiKey;
    private String prePrompt;
}
