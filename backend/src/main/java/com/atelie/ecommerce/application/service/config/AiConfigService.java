package com.atelie.ecommerce.application.service.config;

import com.atelie.ecommerce.domain.config.gateway.AiConfigGateway;
import com.atelie.ecommerce.domain.config.model.AiConfig;
import com.atelie.ecommerce.domain.exception.NotFoundException;
import lombok.RequiredArgsConstructor;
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
        return aiConfigGateway.findByNomeIa("Gemini")
                .orElseThrow(() -> new NotFoundException(
                        "Configuração do Gemini não encontrada. Configure no painel primeiro."));
    }

    @Transactional
    public AiConfig saveConfig(AiConfig config) {
        if (config.getId() == null) {
            config.setId(UUID.randomUUID());
            config.setCreatedAt(LocalDateTime.now());
        }

        Optional<AiConfig> existing = aiConfigGateway.findByNomeIa(config.getNomeIa());
        if (existing.isPresent() && !existing.get().getId().equals(config.getId())) {
            AiConfig toUpdate = existing.get();
            toUpdate.setApiKey(config.getApiKey());
            toUpdate.setPrePrompt(config.getPrePrompt());
            toUpdate.setUpdatedAt(LocalDateTime.now());
            return aiConfigGateway.save(toUpdate);
        }

        config.setUpdatedAt(LocalDateTime.now());
        return aiConfigGateway.save(config);
    }
}
