package com.atelie.ecommerce.application.dto.config;

import java.time.LocalDateTime;
import java.util.UUID;
import lombok.Builder;
import lombok.Data;




@Data
@Builder
public class AiConfigResponse {
    private UUID id;
    private String nomeIa;
    private String prePrompt;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
