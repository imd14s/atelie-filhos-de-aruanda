package com.atelie.ecommerce.api.integration;

import com.atelie.ecommerce.application.integration.MarketplaceCoreService;
import com.atelie.ecommerce.domain.integration.model.MarketplaceIntegration;
import com.atelie.ecommerce.api.integration.dto.MarketplaceIntegrationResponse;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/integrations")
public class IntegrationsController {

    private final MarketplaceCoreService coreService;

    public IntegrationsController(MarketplaceCoreService coreService) {
        this.coreService = coreService;
    }

    @PostMapping("/accounts")
    public ResponseEntity<MarketplaceIntegrationResponse> createAccount(@RequestBody Map<String, String> body) {
        String provider = body.get("provider");
        String accountName = body.get("accountName");
        return ResponseEntity.ok(toResponse(coreService.createIntegration(provider, accountName)));
    }

    @GetMapping("/accounts")
    public ResponseEntity<List<MarketplaceIntegrationResponse>> getAccounts() {
        return ResponseEntity.ok(coreService.getAllIntegrations().stream()
                .map(this::toResponse)
                .collect(Collectors.toList()));
    }

    @PostMapping("/{provider}/credentials")
    public ResponseEntity<MarketplaceIntegrationResponse> saveCredentials(
            @PathVariable String provider,
            @RequestBody Map<String, String> credentials) {
        return ResponseEntity.ok(toResponse(coreService.saveCredentialsByProvider(provider, credentials)));
    }

    @GetMapping("/{provider}/auth-url")
    public ResponseEntity<Map<String, String>> getAuthUrl(
            @PathVariable String provider,
            @RequestParam String redirectUri) {
        String url = coreService.getAuthorizationUrlByProvider(provider, redirectUri);
        return ResponseEntity.ok(Map.of("url", url));
    }

    @GetMapping("/{provider}/callback")
    public ResponseEntity<String> handleCallback(
            @PathVariable String provider,
            @RequestParam String code,
            @RequestParam String redirectUri,
            @RequestParam(required = false) String state) {
        coreService.handleCallback(provider, code, redirectUri, state);
        return ResponseEntity.ok("Autenticação finalizada com sucesso! Você pode fechar esta janela.");
    }

    @GetMapping("/{provider}/status")
    public ResponseEntity<Map<String, Object>> getStatus(@PathVariable String provider) {
        return coreService.getIntegrationByProvider(provider)
                .map(i -> {
                    Map<String, Object> response = new java.util.HashMap<>();
                    response.put("id", i.getId());
                    response.put("provider", i.getProvider());
                    response.put("accountName", i.getAccountName());
                    response.put("active", i.isActive());
                    response.put("configured", i.isConfigured());
                    response.put("updatedAt", i.getUpdatedAt());
                    return ResponseEntity.ok(response);
                })
                .orElse(ResponseEntity.ok(Map.of("provider", provider, "active", false, "configured", false)));
    }

    @PostMapping("/accounts/{integrationId}/export-product/{productId}")
    public ResponseEntity<Map<String, String>> exportProduct(
            @PathVariable UUID integrationId,
            @PathVariable UUID productId) {
        coreService.exportProductById(integrationId, productId);
        return ResponseEntity.ok(Map.of("message", "Product exported successfully"));
    }

    @PostMapping("/{provider}/test-connection")
    public ResponseEntity<Map<String, String>> testConnection(@PathVariable String provider,
            @RequestBody Map<String, String> credentials) {
        coreService.testConnection(provider, credentials);
        return ResponseEntity.ok(Map.of("message", "Conexão testada com sucesso para " + provider));
    }

    @PostMapping("/{provider}/sync")
    public ResponseEntity<Map<String, Object>> syncProducts(@PathVariable String provider) {
        int count = coreService.syncProductsByProvider(provider);
        return ResponseEntity.ok(Map.of(
                "message", "Sincronização concluída com sucesso",
                "count", count));
    }

    private MarketplaceIntegrationResponse toResponse(MarketplaceIntegration domain) {
        if (domain == null) return null;
        return MarketplaceIntegrationResponse.builder()
                .id(domain.getId())
                .provider(domain.getProvider())
                .accountName(domain.getAccountName())
                .externalSellerId(domain.getExternalSellerId())
                .active(domain.isActive())
                .configured(domain.isConfigured())
                .createdAt(domain.getCreatedAt())
                .updatedAt(domain.getUpdatedAt())
                .build();
    }
}
