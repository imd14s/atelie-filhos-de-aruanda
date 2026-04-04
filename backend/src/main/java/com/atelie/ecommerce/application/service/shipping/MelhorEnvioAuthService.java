package com.atelie.ecommerce.application.service.shipping;

import com.atelie.ecommerce.domain.exception.ShippingException;
import com.atelie.ecommerce.infrastructure.persistence.service.jpa.JpaServiceProviderConfigRepository;
import com.atelie.ecommerce.infrastructure.persistence.service.jpa.JpaServiceProviderRepository;
import com.atelie.ecommerce.infrastructure.persistence.service.model.ServiceProviderConfigEntity;
import com.atelie.ecommerce.infrastructure.shipping.melhorenvio.MelhorEnvioClient;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@Service
public class MelhorEnvioAuthService {

    private static final Logger log = LoggerFactory.getLogger(MelhorEnvioAuthService.class);
    private static final String DRIVER_KEY = "shipping.melhorenvio";

    private final MelhorEnvioClient client;
    private final JpaServiceProviderConfigRepository configRepository;
    private final JpaServiceProviderRepository providerRepository;
    private final ObjectMapper objectMapper;

    public MelhorEnvioAuthService(
            MelhorEnvioClient client,
            JpaServiceProviderConfigRepository configRepository,
            JpaServiceProviderRepository providerRepository,
            ObjectMapper objectMapper) {
        this.client = client;
        this.configRepository = configRepository;
        this.providerRepository = providerRepository;
        this.objectMapper = objectMapper;
    }

    private ServiceProviderConfigEntity getConfigEntity() {
        return providerRepository.findByCode("MELHOR_ENVIO")
                .flatMap(provider -> configRepository.findTopByProviderIdAndEnvironmentIgnoreCaseOrderByVersionDesc(provider.getId(), "PRODUCTION"))
                .orElseThrow(() -> new ShippingException("Provedor ou Configuração de frete não encontrada para o Melhor Envio"));
    }

    private Map<String, Object> parseJson(String json) {
        try {
            return objectMapper.readValue(json, new TypeReference<Map<String, Object>>() {});
        } catch (Exception e) {
            throw new ShippingException("Falha ao analisar JSON de configuração do Melhor Envio", e);
        }
    }

    private String toJson(Map<String, Object> map) {
        try {
            return objectMapper.writeValueAsString(map);
        } catch (Exception e) {
            throw new ShippingException("Falha ao serializar JSON de configuração do Melhor Envio", e);
        }
    }

    @Transactional
    public String getValidToken(String providerName) {
        ServiceProviderConfigEntity configEntity = getConfigEntity();
        Map<String, Object> config = parseJson(configEntity.getConfigJson());

        // Default to entity exact environment if mode is missing in JSON
        String mode = (String) config.getOrDefault("mode", configEntity.getEnvironment());
        String baseUrl = "sandbox".equalsIgnoreCase(mode)
                ? "https://sandbox.melhorenvio.com.br"
                : "https://www.melhorenvio.com.br";

        log.info("[MELHOR-ENVIO] Recuperando token para modo: {} ({})", mode, baseUrl);

        String accessToken = (String) config.getOrDefault("accessToken", config.get("token"));
        String refreshToken = (String) config.get("refreshToken");
        String expiresAtStr = (String) config.get("expiresAt");

        if (accessToken == null || accessToken.isBlank()) {
            throw new ShippingException("Falha na Cotação: O 'Token' do Melhor Envio não foi configurado no Painel Admin.");
        }

        boolean isOAuthToken = refreshToken != null && !refreshToken.isBlank();

        if (isOAuthToken && isExpired(expiresAtStr)) {
            log.info("[MELHOR-ENVIO] Token O-Auth expirado ou ausente. Iniciando renovação para o modo: {}", mode);

            String clientId = (String) config.get("client_id");
            String clientSecret = (String) config.get("client_secret");

            if (clientId == null || clientSecret == null) {
                log.warn("[MELHOR-ENVIO] O refreshToken existe mas falta client_id/client_secret. Retornando token vencido na esperança de milagre.");
                return accessToken;
            }

            try {
                Map<String, Object> response = client.refreshToken(baseUrl, clientId, clientSecret, refreshToken);

                accessToken = (String) response.get("access_token");
                String newRefreshToken = (String) response.get("refresh_token");
                Integer expiresIn = (Integer) response.get("expires_in"); // segundos

                LocalDateTime expiresAt = LocalDateTime.now().plusSeconds(expiresIn - 60); // 1 minuto de margem

                // Update configuration map
                Map<String, Object> updatedConfig = new HashMap<>(config);
                updatedConfig.put("accessToken", accessToken);
                updatedConfig.put("refreshToken", newRefreshToken != null ? newRefreshToken : refreshToken);
                updatedConfig.put("expiresAt", expiresAt.toString());

                // Create a new version of the config
                UUID providerId = configEntity.getProviderId();
                int newVersion = configEntity.getVersion() + 1;

                ServiceProviderConfigEntity newConfigEntity = new ServiceProviderConfigEntity();
                newConfigEntity.setId(UUID.randomUUID());
                newConfigEntity.setProviderId(providerId);
                newConfigEntity.setEnvironment("PRODUCTION");
                newConfigEntity.setConfigJson(toJson(updatedConfig));
                newConfigEntity.setVersion(newVersion);
                newConfigEntity.setActive(true);
                newConfigEntity.setUpdatedAt(LocalDateTime.now());

                configRepository.save(newConfigEntity);

                log.info("[MELHOR-ENVIO] Token renovado com sucesso (Nova Versão: {}). Expira em: {}", newVersion, expiresAt);
            } catch (Exception e) {
                log.error("[MELHOR-ENVIO] Falha ao renovar token O-Auth", e);
                throw new ShippingException("Falha crítica na renovação do token dinâmico do Melhor Envio: " + e.getMessage());
            }
        } else if (!isOAuthToken) {
             log.info("[MELHOR-ENVIO] Operando com Token de Acesso Pessoal estático (Mecanismo Padrão Antigo). Ignorando validação de vencimento.");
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
        try {
            ServiceProviderConfigEntity configEntity = getConfigEntity();
            Map<String, Object> config = parseJson(configEntity.getConfigJson());
            String mode = (String) config.getOrDefault("mode", configEntity.getEnvironment());
            return "sandbox".equalsIgnoreCase(mode)
                    ? "https://sandbox.melhorenvio.com.br"
                    : "https://www.melhorenvio.com.br";
        } catch (Exception e) {
            log.warn("[MELHOR-ENVIO] Falha ao recuperar config_json para deduzir URL base, caindo em fallback seguro de sandbox.", e);
            return "https://sandbox.melhorenvio.com.br";
        }
    }
}
