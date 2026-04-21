package com.atelie.ecommerce.application.dto.config;

import java.util.UUID;

import jakarta.validation.constraints.NotBlank;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;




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
    
    private String prePrompt;
}
