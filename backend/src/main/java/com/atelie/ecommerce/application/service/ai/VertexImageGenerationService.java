package com.atelie.ecommerce.application.service.ai;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import lombok.extern.slf4j.Slf4j;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.util.StreamUtils;
import org.springframework.web.client.RestClient;

import com.atelie.ecommerce.application.service.company.BrandIdentityService;
import com.atelie.ecommerce.application.service.config.AiConfigService;
import com.atelie.ecommerce.domain.config.model.AiConfig;
import com.atelie.ecommerce.domain.exception.BusinessException;
import com.atelie.ecommerce.domain.media.MediaGateway;
import com.atelie.ecommerce.domain.media.model.MediaAsset;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

/**
 * Gera a imagem de CAPA de um artigo de blog via Vertex AI (Imagen), a partir do
 * título + pré-prompt de capa, e a persiste no storage de mídia devolvendo a URL
 * pública.
 *
 * <p>Reusa a mesma configuração/credencial do Vertex (linha "Gemini" no DB), mas
 * com o modelo de imagem ({@link AiConfig#getImageModel()}, default
 * {@value #DEFAULT_IMAGE_MODEL}). Chama o endpoint {@code :predict} do Imagen, cujo
 * retorno é a imagem em base64.
 */
@Slf4j
@Service
public class VertexImageGenerationService {

	/** Modelo Imagen usado quando a config não especifica um. */
	static final String DEFAULT_IMAGE_MODEL = "imagen-3.0-generate-002";
	/** Proporção da capa (paisagem, adequada ao topo do artigo). */
	private static final String COVER_ASPECT_RATIO = "16:9";
	private static final int RESPONSE_SNIPPET_LIMIT = 1200;
	private static final String CONFIG_NAME = "Gemini";

	private final AiConfigService aiConfigService;
	private final VertexCredentialProvider credentialProvider;
	private final MediaGateway mediaGateway;
	private final ObjectMapper objectMapper;
	private BrandIdentityService brandIdentityService;
	private final RestClient restClient = RestClient.builder().requestFactory(new SimpleClientHttpRequestFactory()).build();

	public VertexImageGenerationService(AiConfigService aiConfigService, VertexCredentialProvider credentialProvider,
			MediaGateway mediaGateway, ObjectMapper objectMapper) {
		this.aiConfigService = aiConfigService;
		this.credentialProvider = credentialProvider;
		this.mediaGateway = mediaGateway;
		this.objectMapper = objectMapper;
	}

	/**
	 * Gera a capa do artigo e a salva no storage.
	 *
	 * @param title          título do artigo (base da geração).
	 * @param content        conteúdo do artigo (HTML; opcional) usado como contexto.
	 * @param instrucaoExtra instrução pontual opcional para esta geração.
	 * @return URL pública da capa gerada e armazenada.
	 */
	public String generateCover(String title, String content, String instrucaoExtra) {
		AiConfig config = resolveVertexConfig();
		String serviceAccountJson = aiConfigService.getDecryptedServiceAccountJson(config);
		String accessToken = credentialProvider.getAccessToken(serviceAccountJson);

		String safeTitle = AiPayloadLimiter.limitTitle(title);
		String safeExtra = AiPayloadLimiter.limitExtra(instrucaoExtra);
		String prompt = buildCoverPrompt(config.getCoverPrePrompt(), safeTitle, content, safeExtra);

		String imageModel = isBlank(config.getImageModel()) ? DEFAULT_IMAGE_MODEL : config.getImageModel().trim();
		String url = "https://" + config.getLocation() + "-aiplatform.googleapis.com/v1/projects/"
				+ config.getProjectId() + "/locations/" + config.getLocation() + "/publishers/google/models/"
				+ imageModel + ":predict";

		Map<String, Object> requestBody = Map.of("instances", List.of(Map.of("prompt", prompt)), "parameters",
				Map.of("sampleCount", 1, "aspectRatio", COVER_ASPECT_RATIO));

		byte[] imageBytes = callImagen(url, accessToken, requestBody);
		MediaAsset asset = mediaGateway.upload(imageBytes, "blog-cover-" + UUID.randomUUID() + ".png", "image/png",
				true);
		return asset.getStorageKey();
	}

	/** Lê e valida a configuração do Vertex no DB (mesma linha "Gemini" do produto). */
	private AiConfig resolveVertexConfig() {
		AiConfig config = aiConfigService.getConfigByName(CONFIG_NAME)
				.orElseThrow(() -> new BusinessException(
						"Configuração de IA não encontrada. Defina o provedor Vertex em Configurações → IA."));
		if (!"vertex".equalsIgnoreCase(config.getProvider())) {
			throw new BusinessException("O provedor de IA configurado não é o Vertex. Ajuste em Configurações → IA.");
		}
		if (isBlank(config.getProjectId()) || isBlank(config.getLocation())
				|| isBlank(config.getServiceAccountJsonEnc())) {
			throw new BusinessException(
					"Configuração do Vertex incompleta: informe projeto, região e o Service Account em Configurações → IA.");
		}
		return config;
	}

	/**
	 * Monta o prompt da imagem na ordem pré-prompt de capa → título → conteúdo do
	 * artigo → instrução extra. O conteúdo (HTML) é convertido em texto e truncado
	 * pelo FIM (últimas linhas) para o prompt inteiro caber em
	 * {@link AiPayloadLimiter#MAX_COVER_PROMPT_CHARS} — pré-prompt, título e extra são
	 * preservados; só o conteúdo é cortado. Package-private para teste direto.
	 *
	 * @param coverPrePrompt pré-prompt de capa configurado (pode ser nulo/vazio).
	 * @param title          título já limitado.
	 * @param content        conteúdo do artigo (HTML; pode ser nulo/vazio).
	 * @param extra          instrução extra já limitada.
	 * @return o prompt final dentro do orçamento de caracteres.
	 */
	String buildCoverPrompt(String coverPrePrompt, String title, String content, String extra) {
		String template = (coverPrePrompt == null || coverPrePrompt.isBlank())
				? "Crie uma imagem de capa elegante e respeitosa para um artigo de blog do " + storeName()
						+ " (Umbanda e Candomblé), sem texto sobreposto."
				: coverPrePrompt;

		// Parte fixa (sempre preservada): pré-prompt + título + extra.
		StringBuilder fixed = new StringBuilder(template);
		fixed.append("\n\nTítulo do artigo: ").append(title);
		if (extra != null && !extra.isBlank()) {
			fixed.append("\n\nInstrução extra para esta geração: ").append(extra);
		}

		String articleText = AiPayloadLimiter.htmlToText(content);
		if (articleText.isBlank()) {
			return fixed.toString();
		}

		// Orçamento restante para o conteúdo, descontando o rótulo que o antecede.
		String contentLabel = "\n\nConteúdo do artigo:\n";
		int remaining = AiPayloadLimiter.MAX_COVER_PROMPT_CHARS - fixed.length() - contentLabel.length();
		String trimmedArticle = AiPayloadLimiter.trimTrailingLinesToBudget(articleText, remaining);
		if (trimmedArticle.isBlank()) {
			return fixed.toString();
		}
		return fixed.append(contentLabel).append(trimmedArticle).toString();
	}

	/** Chama o Imagen e devolve os bytes da imagem gerada. */
	private byte[] callImagen(String url, String accessToken, Map<String, Object> requestBody) {
		String responseRaw;
		try {
			responseRaw = restClient.post().uri(url).header("Authorization", "Bearer " + accessToken)
					.contentType(MediaType.APPLICATION_JSON).body(requestBody).exchange((request, response) -> {
						String body = StreamUtils.copyToString(response.getBody(), StandardCharsets.UTF_8);
						if (response.getStatusCode().isError()) {
							log.error("Imagen HTTP {} — corpo cru: {}", response.getStatusCode().value(), body);
							throw new BusinessException("Vertex (Imagen) retornou HTTP "
									+ response.getStatusCode().value() + ". Resposta: " + snippet(body));
						}
						return body;
					});
		} catch (BusinessException businessException) {
			throw businessException;
		} catch (Exception exception) {
			log.error("Falha de comunicação com o Vertex (Imagen)", exception);
			throw new BusinessException("Falha ao comunicar com o Vertex (Imagen): " + exception.getMessage());
		}
		return parseImageBytes(responseRaw);
	}

	/**
	 * Extrai os bytes da imagem (base64) da resposta crua do Imagen.
	 * Package-private para teste direto sem HTTP.
	 *
	 * @param responseRaw corpo cru da resposta do Imagen.
	 * @return bytes da imagem PNG gerada.
	 */
	byte[] parseImageBytes(String responseRaw) {
		JsonNode root;
		try {
			root = objectMapper.readTree(responseRaw);
		} catch (Exception exception) {
			log.error("Resposta do Imagen não é JSON válido. Corpo cru: {}", responseRaw);
			throw new BusinessException("Resposta da IA ilegível (não é JSON): " + snippet(responseRaw));
		}

		if (root.has("error")) {
			String message = root.path("error").path("message").asText("desconhecido");
			log.error("Imagen retornou erro estruturado. Corpo cru: {}", responseRaw);
			throw new BusinessException("Vertex (Imagen) recusou a requisição: " + message);
		}

		JsonNode predictions = root.path("predictions");
		if (!predictions.isArray() || predictions.isEmpty()) {
			log.error("Imagen não retornou predições. Corpo cru: {}", responseRaw);
			throw new BusinessException("A IA não retornou nenhuma imagem. Resposta: " + snippet(responseRaw));
		}

		JsonNode first = predictions.path(0);
		String base64 = first.path("bytesBase64Encoded").asText("");
		if (base64.isBlank()) {
			// Imagen bloqueia conteúdo sensível devolvendo a predição sem bytes, com o motivo.
			String reason = first.path("raiFilteredReason").asText("");
			log.error("Imagen não retornou bytes da imagem (raiFilteredReason='{}'). Corpo cru: {}", reason,
					responseRaw);
			String detail = reason.isBlank() ? snippet(responseRaw) : reason;
			throw new BusinessException("A IA não gerou a imagem (possível bloqueio de conteúdo): " + detail);
		}

		try {
			return Base64.getDecoder().decode(base64);
		} catch (IllegalArgumentException exception) {
			log.error("Bytes base64 inválidos na resposta do Imagen.");
			throw new BusinessException("A imagem gerada veio corrompida (base64 inválido).");
		}
	}

	/** Recorta um trecho da resposta crua para logs/erros sem despejar payloads enormes. */
	private String snippet(String value) {
		if (value == null) {
			return "(vazia)";
		}
		String oneLine = value.replaceAll("\\s+", " ").strip();
		return oneLine.length() <= RESPONSE_SNIPPET_LIMIT ? oneLine
				: oneLine.substring(0, RESPONSE_SNIPPET_LIMIT) + "…[truncado]";
	}

	private boolean isBlank(String value) {
		return value == null || value.isBlank();
	}

	/**
	 * Recebe a identidade da loja (cadastro da empresa). Opcional: sem ela, os
	 * prompts padrão usam o nome padrão da loja.
	 *
	 * @param brandIdentityService identidade da loja
	 */
	@Autowired(required = false)
	public void setBrandIdentityService(BrandIdentityService brandIdentityService) {
		this.brandIdentityService = brandIdentityService;
	}

	/**
	 * Nome da loja usado no prompt padrão.
	 *
	 * @return nome cadastrado na empresa ou o nome padrão
	 */
	private String storeName() {
		return BrandIdentityService.currentOrDefault(brandIdentityService).storeName();
	}
}
