package com.atelie.ecommerce.api.config.dto;

import jakarta.validation.constraints.NotBlank;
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
    
    @NotBlank(message = "O nome da IA é obrigatório")
    private String nomeIa;
    
    @NotBlank(message = "A chave de API é obrigatória")
    private String apiKey;
    
    private String prePrompt;
}
