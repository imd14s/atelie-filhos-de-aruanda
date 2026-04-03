package com.atelie.ecommerce.domain.config.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Modelo de domínio para configurações de IA.
 * Abstrai a implementação de infraestrutura.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AiConfig {
    private UUID id;
    private String nomeIa;
    private String apiKey;
    private String prePrompt;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
