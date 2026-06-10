package com.atelie.ecommerce.application.service.config;

import java.util.List;
import java.util.Optional;

import lombok.RequiredArgsConstructor;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.atelie.ecommerce.domain.config.gateway.AiConfigGateway;
import com.atelie.ecommerce.domain.config.model.AiConfig;
import com.atelie.ecommerce.domain.exception.NotFoundException;

@Service
@RequiredArgsConstructor
public class AiConfigService {

	private final AiConfigGateway aiConfigGateway;
	private final com.atelie.ecommerce.infrastructure.security.EncryptionUtility encryptionUtility;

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
			return AiConfig.builder().nomeIa("Gemini").build();
		}
		return aiConfigGateway.findByNomeIa("Gemini").orElseThrow(() -> new NotFoundException(
				"Configuração do Gemini não encontrada. Configure no painel primeiro ou defina app.ai.gemini-api-key."));
	}

	public String getGeminiApiKey() {
		return (geminiApiKey != null && !geminiApiKey.isBlank()) ? geminiApiKey : null;
	}

	@Transactional
	public AiConfig saveConfig(AiConfig config) {
		return aiConfigGateway.save(config);
	}

	/**
	 * Salva a configuração tratando o Service Account JSON: se um JSON em texto puro
	 * for informado, ele é CRIPTOGRAFADO e gravado; se vier em branco/nulo, o valor
	 * já salvo é preservado (rotação parcial não apaga a credencial existente).
	 *
	 * @param config             configuração de domínio (sem o segredo cru).
	 * @param plainServiceAccountJson Service Account JSON em texto puro ou null/blank.
	 * @return a configuração persistida.
	 */
	@Transactional
	public AiConfig saveConfig(AiConfig config, String plainServiceAccountJson) {
		if (plainServiceAccountJson != null && !plainServiceAccountJson.isBlank()) {
			config.setServiceAccountJsonEnc(encryptionUtility.encrypt(plainServiceAccountJson.trim()));
		} else {
			aiConfigGateway.findByNomeIa(config.getNomeIa())
					.ifPresent(existing -> config.setServiceAccountJsonEnc(existing.getServiceAccountJsonEnc()));
		}
		return aiConfigGateway.save(config);
	}

	/**
	 * Decripta o Service Account JSON de uma configuração para uso no minto do token.
	 *
	 * @param config configuração de domínio.
	 * @return o JSON em texto puro, ou null se não houver/credencial inválida.
	 */
	public String getDecryptedServiceAccountJson(AiConfig config) {
		if (config == null || config.getServiceAccountJsonEnc() == null) {
			return null;
		}
		return encryptionUtility.decrypt(config.getServiceAccountJsonEnc());
	}
}
