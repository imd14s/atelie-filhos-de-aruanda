package com.atelie.ecommerce.application.service.config;

import com.atelie.ecommerce.domain.config.gateway.AiConfigGateway;
import com.atelie.ecommerce.domain.config.model.AiConfig;
import com.atelie.ecommerce.domain.exception.NotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AiConfigService {

    private final AiConfigGateway aiConfigGateway;

    @Value("${app.ai.gemini-api-key:}")
    private String geminiApiKey;

    @Transactional(readOnly = true)
    public List<AiConfig> getAllConfigs() {
        return aiConfigGateway.findAll();
    }

    @Transactional(readOnly = true)
    public Optional<AiConfig> getConfigByName(String nomeIa) {
        return aiConfigGateway.findByNomeIa(nomeIa);
    }

    @Transactional(readOnly = true)
    public AiConfig getGeminiConfig() {
        if (geminiApiKey != null && !geminiApiKey.isBlank()) {
            return AiConfig.builder()
                    .nomeIa("Gemini")
                    .apiKey(geminiApiKey)
                    .build();
        }
        return aiConfigGateway.findByNomeIa("Gemini")
                .orElseThrow(() -> new NotFoundException(
                        "Configuração do Gemini não encontrada. Configure no painel primeiro ou defina app.ai.gemini-api-key."));
    }

    public String getGeminiApiKey() {
        if (geminiApiKey != null && !geminiApiKey.isBlank()) {
            return geminiApiKey;
        }
        return aiConfigGateway.findByNomeIa("Gemini")
                .map(AiConfig::getApiKey)
                .orElse(null);
    }

    @Transactional
    public AiConfig saveConfig(AiConfig config) {
        return aiConfigGateway.save(config);
    }
}
