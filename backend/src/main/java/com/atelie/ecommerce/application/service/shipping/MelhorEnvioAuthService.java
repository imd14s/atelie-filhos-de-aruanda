package com.atelie.ecommerce.application.service.shipping;

import com.atelie.ecommerce.infrastructure.persistence.shipping.JpaShippingProviderRepository;
import com.atelie.ecommerce.infrastructure.persistence.shipping.entity.ShippingProviderEntity;
import com.atelie.ecommerce.infrastructure.shipping.melhorenvio.MelhorEnvioClient;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

@Service
public class MelhorEnvioAuthService {

    private static final Logger log = LoggerFactory.getLogger(MelhorEnvioAuthService.class);

    private final MelhorEnvioClient client;
    private final JpaShippingProviderRepository repository;

    public MelhorEnvioAuthService(MelhorEnvioClient client, JpaShippingProviderRepository repository) {
        this.client = client;
        this.repository = repository;
    }

    @Transactional
    public String getValidToken(String providerName) {
        ShippingProviderEntity provider = repository.findByName(providerName)
                .orElseThrow(() -> new RuntimeException("Provedor de frete não encontrado: " + providerName));

        Map<String, Object> config = provider.getConfig();
        if (config == null) {
            throw new RuntimeException("Configuração do Melhor Envio está ausente.");
        }

        String mode = (String) config.getOrDefault("mode", "sandbox");
        String baseUrl = "sandbox".equalsIgnoreCase(mode) 
                ? "https://sandbox.melhorenvio.com.br" 
                : "https://api.melhorenvio.com.br";

        String accessToken = (String) config.get("accessToken");
        String refreshToken = (String) config.get("refreshToken");
        String expiresAtStr = (String) config.get("expiresAt");

        if (accessToken == null || isExpired(expiresAtStr)) {
            log.info("[MELHOR-ENVIO] Token expirado ou ausente. Iniciando renovação para o modo: {}", mode);
            
            String clientId = (String) config.get("client_id");
            String clientSecret = (String) config.get("client_secret");

            if (refreshToken == null || clientId == null || clientSecret == null) {
                log.error("[MELHOR-ENVIO] Credenciais para refresh de token incompletas no banco de dados.");
                throw new RuntimeException("Credenciais do Melhor Envio (client_id, client_secret, refresh_token) são obrigatórias.");
            }

            try {
                Map<String, Object> response = client.refreshToken(baseUrl, clientId, clientSecret, refreshToken);
                
                accessToken = (String) response.get("access_token");
                refreshToken = (String) response.get("refresh_token");
                Integer expiresIn = (Integer) response.get("expires_in"); // segundos

                LocalDateTime expiresAt = LocalDateTime.now().plusSeconds(expiresIn - 60); // 1 minuto de margem de segurança
                
                config.put("accessToken", accessToken);
                config.put("refreshToken", refreshToken);
                config.put("expiresAt", expiresAt.toString());
                
                provider.setConfig(new HashMap<>(config)); // Garantir que o Hibernate detecte a mudança no JSONB
                repository.save(provider);
                
                log.info("[MELHOR-ENVIO] Token renovado com sucesso. Expira em: {}", expiresAt);
            } catch (Exception e) {
                log.error("[MELHOR-ENVIO] Falha ao renovar token", e);
                throw new RuntimeException("Falha crítica na renovação do token do Melhor Envio: " + e.getMessage());
            }
        }

        return accessToken;
    }

    private boolean isExpired(String expiresAtStr) {
        if (expiresAtStr == null) return true;
        try {
            LocalDateTime expiresAt = LocalDateTime.parse(expiresAtStr);
            return LocalDateTime.now().isAfter(expiresAt);
        } catch (Exception e) {
            return true;
        }
    }
    
    public String getBaseUrl(String providerName) {
        return repository.findByName(providerName)
                .map(p -> {
                    String mode = (String) p.getConfig().getOrDefault("mode", "sandbox");
                    return "sandbox".equalsIgnoreCase(mode) 
                            ? "https://sandbox.melhorenvio.com.br" 
                            : "https://api.melhorenvio.com.br";
                })
                .orElse("https://sandbox.melhorenvio.com.br");
    }
}
