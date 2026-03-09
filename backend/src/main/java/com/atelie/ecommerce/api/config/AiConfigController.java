package com.atelie.ecommerce.api.config;

import com.atelie.ecommerce.application.service.config.AiConfigService;
import com.atelie.ecommerce.infrastructure.persistence.config.AiConfigEntity;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

import java.util.stream.Collectors;
import com.atelie.ecommerce.api.config.dto.AiConfigResponse;

@RestController
@RequestMapping("/api/configs/ai")
public class AiConfigController {

    private final AiConfigService aiConfigService;

    public AiConfigController(AiConfigService aiConfigService) {
        this.aiConfigService = aiConfigService;
    }

    @GetMapping
    public ResponseEntity<List<AiConfigResponse>> getAll() {
        List<AiConfigResponse> responses = aiConfigService.getAllConfigs()
                .stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
        return ResponseEntity.ok(responses);
    }

    @GetMapping("/{nomeIa}")
    public ResponseEntity<AiConfigResponse> getByName(@PathVariable String nomeIa) {
        return aiConfigService.getConfigByName(nomeIa)
                .map(this::toResponse)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @PostMapping
    public ResponseEntity<AiConfigResponse> save(@RequestBody AiConfigEntity config) {
        AiConfigEntity saved = aiConfigService.saveConfig(config);
        return ResponseEntity.ok(toResponse(saved));
    }

    private AiConfigResponse toResponse(AiConfigEntity entity) {
        if (entity == null) return null;
        return AiConfigResponse.builder()
                .id(entity.getId())
                .nomeIa(entity.getNomeIa())
                .prePrompt(entity.getPrePrompt())
                .createdAt(entity.getCreatedAt())
                .updatedAt(entity.getUpdatedAt())
                .hasApiKey(entity.getApiKey() != null && !entity.getApiKey().isBlank())
                .build();
    }
}
