package com.atelie.ecommerce.application.service.config;

import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.atelie.ecommerce.domain.config.gateway.AiConfigGateway;
import com.atelie.ecommerce.domain.config.model.AiConfig;
import com.atelie.ecommerce.domain.exception.NotFoundException;

import java.util.List;
import java.util.Optional;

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
                    .build();
        }
        return aiConfigGateway.findByNomeIa("Gemini")
                .orElseThrow(() -> new NotFoundException(
                        "Configuração do Gemini não encontrada. Configure no painel primeiro ou defina app.ai.gemini-api-key."));
    }

    public String getGeminiApiKey() {
        return (geminiApiKey != null && !geminiApiKey.isBlank()) ? geminiApiKey : null;
    }

    @Transactional
    public AiConfig saveConfig(AiConfig config) {
        return aiConfigGateway.save(config);
    }
}
