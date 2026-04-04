package com.atelie.ecommerce.api.config;

import com.atelie.ecommerce.api.config.dto.AiConfigRequest;
import com.atelie.ecommerce.api.config.dto.AiConfigResponse;
import com.atelie.ecommerce.application.service.config.AiConfigService;
import com.atelie.ecommerce.domain.config.model.AiConfig;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.stream.Collectors;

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
    }    @GetMapping("/{nomeIa}")
    public ResponseEntity<AiConfigResponse> getByName(@PathVariable String nomeIa) {
        return aiConfigService.getConfigByName(nomeIa)
                .map(this::toResponse)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @PostMapping
    public ResponseEntity<AiConfigResponse> save(@Valid @RequestBody AiConfigRequest request) {
        AiConfig domain = AiConfig.builder()
                .id(request.getId())
                .nomeIa(request.getNomeIa())
                .apiKey(request.getApiKey())
                .prePrompt(request.getPrePrompt())
                .build();
        AiConfig saved = aiConfigService.saveConfig(domain);
        return ResponseEntity.status(HttpStatus.CREATED).body(toResponse(saved));
    }

    private AiConfigResponse toResponse(AiConfig domain) {
        if (domain == null) return null;
        return AiConfigResponse.builder()
                .id(domain.getId())
                .nomeIa(domain.getNomeIa())
                .prePrompt(domain.getPrePrompt())
                .createdAt(domain.getCreatedAt())
                .updatedAt(domain.getUpdatedAt())
                .hasApiKey(domain.getApiKey() != null && !domain.getApiKey().isBlank())
                .build();
    }
}
