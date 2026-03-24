package com.atelie.ecommerce.api.config.dto;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.UUID;

@Data
@Builder
public class AiConfigResponse {
    private UUID id;
    private String nomeIa;
    private String prePrompt;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private boolean hasApiKey;
}
