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
	 * Salva a configuração de IA fazendo UPSERT por {@code nomeIa}: se já existe uma
	 * config com esse nome, reusa o id dela (UPDATE no lugar de INSERT) — evitando
	 * linhas duplicadas, já que a tela não envia o id. Trata o Service Account JSON:
	 * se um JSON em texto puro for informado, é CRIPTOGRAFADO e gravado; se vier em
	 * branco/nulo, o valor já salvo é preservado (rotação parcial não apaga a credencial).
	 *
	 * @param config             configuração de domínio (sem o segredo cru).
	 * @param plainServiceAccountJson Service Account JSON em texto puro ou null/blank.
	 * @return a configuração persistida.
	 */
	@Transactional
	public AiConfig saveConfig(AiConfig config, String plainServiceAccountJson) {
		AiConfig existing = aiConfigGateway.findByNomeIa(config.getNomeIa()).orElse(null);
		if (existing != null) {
			// Reusa a linha existente: atualiza no lugar em vez de inserir uma duplicata.
			// Preserva o created_at original — o request não o traz e, num UPDATE, o
			// @PreUpdate só toca updated_at; sem isso o created_at (NOT NULL) iria a null.
			config.setId(existing.getId());
			config.setCreatedAt(existing.getCreatedAt());
		}

		if (plainServiceAccountJson != null && !plainServiceAccountJson.isBlank()) {
			config.setServiceAccountJsonEnc(encryptionUtility.encrypt(plainServiceAccountJson.trim()));
		} else if (existing != null) {
			config.setServiceAccountJsonEnc(existing.getServiceAccountJsonEnc());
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
