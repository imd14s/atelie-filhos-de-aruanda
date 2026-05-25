package com.atelie.ecommerce.application.service.config;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.atelie.ecommerce.domain.service.model.ServiceProviderConfig;
import com.atelie.ecommerce.domain.service.port.ServiceProviderConfigGateway;

@Service
@RequiredArgsConstructor
public class ServiceProviderConfigService {

	private final ServiceProviderConfigGateway gateway;

	@Transactional(readOnly = true)
	public List<ServiceProviderConfig> listAll() {
		return gateway.findAll();
	}

	@Transactional(readOnly = true)
	public Optional<ServiceProviderConfig> getConfig(UUID providerId, String environment) {
		return gateway.findTopByProviderIdAndEnvironmentOrderByVersionDesc(providerId, environment);
	}

	private final com.fasterxml.jackson.databind.ObjectMapper objectMapper = new com.fasterxml.jackson.databind.ObjectMapper();

  @Transactional
  public ServiceProviderConfig upsert(UUID providerId, String environment, String providerCode, String configJson) {
    validateWebhookUrl(configJson);
    String scrubbedJson = scrubSensitiveData(configJson);
		Optional<ServiceProviderConfig> current = gateway
				.findTopByProviderIdAndEnvironmentOrderByVersionDesc(providerId, environment);

		ServiceProviderConfig config = ServiceProviderConfig.builder().providerId(providerId).environment(environment)
				.providerCode(providerCode).configJson(scrubbedJson)
				.version(current.map(existing -> existing.getVersion() + 1).orElse(1)).updatedAt(LocalDateTime.now()).active(true)
				.build();

		ServiceProviderConfig saved = gateway.save(config);
		gateway.refresh();
		return saved;
	}

  private String scrubSensitiveData(String json) {
    if (json == null || json.isBlank())
      return json;
    try {
      var dataMap = objectMapper.readValue(json, java.util.Map.class);

      // Lista de chaves que NUNCA devem ir para o banco
      java.util.List<String> sensitiveKeys = java.util.List.of("token", "accessToken", "access_token", "secret",
          "secretKey", "publicKey", "public_key", "clientSecret", "client_secret", "webhookSecret",
          "webhook_secret", "test_credentials", "production_credentials");

      boolean modified = false;
      for (String sensitiveKey : sensitiveKeys) {
        if (dataMap.containsKey(sensitiveKey)) {
          dataMap.remove(sensitiveKey);
          modified = true;
        }
      }

      return modified ? objectMapper.writeValueAsString(dataMap) : json;
    } catch (Exception exception) {
      return json; // Em caso de erro no parse, mantém o original para não quebrar a funcionalidade
    }
  }

  @SuppressWarnings("unchecked")
  private void validateWebhookUrl(String configJson) {
    if (configJson == null || configJson.isBlank()) {
      return;
    }
    try {
      var dataMap = objectMapper.readValue(configJson, java.util.Map.class);
      Object webhooks = dataMap.get("webhooks");
      if (webhooks instanceof java.util.Map<?, ?> webhooksMap) {
        Object urlValue = webhooksMap.get("url");
        if (urlValue instanceof String urlStr && !urlStr.isBlank()) {
          WebhookUrlValidator.ValidationResult result = WebhookUrlValidator.validate(urlStr);
          if (!result.safe()) {
            throw new IllegalArgumentException(
                "notification_url inválida: " + result.reason());
          }
        }
      }
    } catch (IllegalArgumentException exception) {
      throw exception;
    } catch (Exception exception) {
      // Se não conseguir parsear o JSON, segue sem validar (não bloqueia fluxo)
    }
  }
}
