package com.atelie.ecommerce.application.service.shipping;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import com.atelie.ecommerce.domain.exception.ShippingException;
import com.atelie.ecommerce.infrastructure.persistence.service.jpa.JpaServiceProviderConfigRepository;
import com.atelie.ecommerce.infrastructure.persistence.service.jpa.JpaServiceProviderRepository;
import com.atelie.ecommerce.infrastructure.persistence.service.model.ServiceProviderConfigEntity;
import com.atelie.ecommerce.infrastructure.shipping.melhorenvio.MelhorEnvioClient;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;

/**
 * Service for Melhor Envio authentication and token management. Supports OAuth2 with dynamic refresh.
 */
@Service
public class MelhorEnvioAuthService {

	private static final Logger log = LoggerFactory.getLogger(MelhorEnvioAuthService.class);

	private final MelhorEnvioClient client;
	private final JpaServiceProviderRepository providerRepo;
	private final JpaServiceProviderConfigRepository configRepo;
	private final ObjectMapper objectMapper;

	@Value("${app.melhorenvio.api-key:}")
	private String apiKey;

	@Value("${app.melhorenvio.mode}")
	private String mode;

	public MelhorEnvioAuthService(MelhorEnvioClient client, JpaServiceProviderRepository providerRepo,
			JpaServiceProviderConfigRepository configRepo, ObjectMapper objectMapper) {
		this.client = client;
		this.providerRepo = providerRepo;
		this.configRepo = configRepo;
		this.objectMapper = objectMapper;
	}

	/**
	 * Retrieves a valid token, either from database or static fallback. Refreshes if expired.
	 *
	 * @param providerName The provider name
	 * @return A valid access token
	 */
	public String getValidToken(String providerName) {
		// 1. Tenta buscar do Banco de Dados (Fluxo OAuth2 Dinâmico)
		Optional<ServiceProviderConfigEntity> configOpt = providerRepo
				.findByCode("MELHOR_ENVIO")
				.flatMap(provider -> configRepo.findTopByProviderIdAndEnvironmentIgnoreCaseOrderByVersionDesc(
						provider.getId(), "PRODUCTION"));

		if (configOpt.isPresent()) {
			return processConfig(configOpt.get());
		}

		// 2. Fallback para API Key estática (Env Var)
		if (apiKey == null || apiKey.isBlank()) {
			throw new ShippingException(
					"Falha na Cotação: O 'Token' do Melhor Envio não foi configurado. Defina app.melhorenvio.api-key.");
		}

		log.info("[MELHOR-ENVIO] Usando token estático para modo: {}", mode);
		return apiKey;
	}

	private String processConfig(ServiceProviderConfigEntity entity) {
		try {
			Map<String, Object> config = objectMapper.readValue(entity.getConfigJson(),
					new TypeReference<Map<String, Object>>() {
					});
			String accessToken = (String) config.get("accessToken");
			String expiresAtStr = (String) config.get("expiresAt");

			if (expiresAtStr != null) {
				LocalDateTime expiresAt = LocalDateTime.parse(expiresAtStr);
				if (expiresAt.isBefore(LocalDateTime.now())) {
					return refreshToken(entity, config);
				}
			}
			return accessToken != null ? accessToken : apiKey;
		} catch (Exception exception) {
			log.error("Erro ao processar config do Melhor Envio: {}", exception.getMessage());
			return apiKey;
		}
	}

	private String refreshToken(ServiceProviderConfigEntity entity, Map<String, Object> config) {
		String clientId = (String) config.get("client_id");
		String clientSecret = (String) config.get("client_secret");
		String refreshToken = (String) config.get("refreshToken");

		if (clientId == null || clientSecret == null || refreshToken == null) {
			log.warn("[MELHOR-ENVIO] Credenciais OAuth incompletas para refresh. Usando token expirado ou estático.");
			return (String) config.getOrDefault("accessToken", apiKey);
		}

		try {
			Map<String, Object> response = client.refreshToken(getBaseUrl(""), clientId, clientSecret, refreshToken);
			String newToken = (String) response.get("access_token");
			String newRefreshToken = (String) response.get("refresh_token");
			Object expiresInObj = response.get("expires_in");
			long expiresIn = expiresInObj instanceof Number number ? number.longValue() : 3600;

			config.put("accessToken", newToken);
			config.put("refreshToken", newRefreshToken);
			config.put("expiresAt", LocalDateTime.now().plusSeconds(expiresIn).toString());

			entity.setConfigJson(objectMapper.writeValueAsString(config));
			configRepo.save(entity);

			return newToken;
		} catch (Exception exception) {
			log.error("[MELHOR-ENVIO] Erro ao renovar token: {}", exception.getMessage());
			return (String) config.getOrDefault("accessToken", apiKey);
		}
	}

	/**
	 * Returns the Melhor Envio base URL based on the configured mode.
	 *
	 * <p>O modo é lido de {@code app.melhorenvio.mode} no {@code application.yml}.
	 * Valores válidos: {@code sandbox} ou {@code production}.
	 *
	 * @param providerName Ignored (mantido para compatibilidade de interface)
	 * @return A URL base apropriada para o ambiente configurado
	 */
	public String getBaseUrl(String providerName) {
		if ("sandbox".equalsIgnoreCase(mode)) {
			return "https://sandbox.melhorenvio.com.br";
		}
		return "https://www.melhorenvio.com.br";
	}
}
