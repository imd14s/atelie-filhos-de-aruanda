package com.atelie.ecommerce.application.service.ai;

import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Map;

import lombok.extern.slf4j.Slf4j;

import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import com.atelie.ecommerce.application.service.config.AiConfigService;
import com.atelie.ecommerce.domain.config.model.AiConfig;
import com.atelie.ecommerce.domain.exception.BusinessException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sksamuel.scrimage.ImmutableImage;
import com.sksamuel.scrimage.webp.WebpWriter;

/**
 * Gera e melhora título e descrição de produto via Vertex AI (Gemini), de forma
 * multimodal (imagem de capa + título + descrição). Aplica:
 * <ul>
 *   <li>aderência ao template via prompt + few-shot (AiConfig.prePrompt) + saída estruturada (responseSchema);</li>
 *   <li>preservação das imagens da descrição ({@link DescriptionImagePreserver});</li>
 *   <li>limites de tamanho ({@link AiPayloadLimiter} + redimensionamento da imagem) para não estourar o modelo;</li>
 *   <li>autenticação via Service Account guardado no DB, com token mintado dinamicamente (rotação sem reboot).</li>
 * </ul>
 */
@Slf4j
@Service
public class VertexProductContentService {

	private static final int MAX_IMAGE_SIDE = 1024;
	private static final int MAX_OUTPUT_TOKENS = 1024;
	private static final String CONFIG_NAME = "Gemini";

	private final AiConfigService aiConfigService;
	private final VertexCredentialProvider credentialProvider;
	private final ObjectMapper objectMapper;
	private final RestClient restClient = RestClient.create();
	private final WebpWriter webpWriter = WebpWriter.DEFAULT;

	public VertexProductContentService(AiConfigService aiConfigService, VertexCredentialProvider credentialProvider,
			ObjectMapper objectMapper) {
		this.aiConfigService = aiConfigService;
		this.credentialProvider = credentialProvider;
		this.objectMapper = objectMapper;
	}

	/** Conteúdo gerado: título e descrição (com as imagens originais reinseridas). */
	public record GeneratedContent(String title, String description) {
	}

	/**
	 * Gera/melhora o conteúdo do produto.
	 *
	 * @param title          título atual informado pelo admin.
	 * @param description     descrição atual (HTML; pode conter `<img>`).
	 * @param imageBase64    imagem de capa em base64 (sem o prefixo data:), ou null.
	 * @param imageMimeType  mime da imagem (ex.: image/webp), ou null.
	 * @param instrucaoExtra instrução pontual opcional para esta geração.
	 * @return título e descrição gerados, com as imagens preservadas.
	 */
	public GeneratedContent generate(String title, String description, String imageBase64, String imageMimeType,
			String instrucaoExtra) {
		AiConfig config = resolveVertexConfig();
		String serviceAccountJson = aiConfigService.getDecryptedServiceAccountJson(config);
		String accessToken = credentialProvider.getAccessToken(serviceAccountJson);

		DescriptionImagePreserver.Extracted extracted = DescriptionImagePreserver.toModelInput(description);
		String safeTitle = AiPayloadLimiter.limitTitle(title);
		String safeDescription = AiPayloadLimiter.limitDescription(extracted.text());
		String safeExtra = AiPayloadLimiter.limitExtra(instrucaoExtra);

		String prompt = buildPrompt(config.getPrePrompt(), safeTitle, safeDescription, safeExtra);
		Map<String, Object> requestBody = buildRequestBody(prompt, imageBase64);

		String url = "https://" + config.getLocation() + "-aiplatform.googleapis.com/v1/projects/"
				+ config.getProjectId() + "/locations/" + config.getLocation() + "/publishers/google/models/"
				+ config.getModel() + ":generateContent";

		GeneratedContent rawContent = callVertex(url, accessToken, requestBody);
		String restoredDescription = DescriptionImagePreserver.restore(rawContent.description(), extracted.imageTags());
		return new GeneratedContent(rawContent.title(), restoredDescription);
	}

	/** Lê e valida a configuração do Vertex no DB. */
	private AiConfig resolveVertexConfig() {
		AiConfig config = aiConfigService.getConfigByName(CONFIG_NAME)
				.orElseThrow(() -> new BusinessException(
						"Configuração de IA não encontrada. Defina o provedor Vertex em Configurações → IA."));
		if (!"vertex".equalsIgnoreCase(config.getProvider())) {
			throw new BusinessException("O provedor de IA configurado não é o Vertex. Ajuste em Configurações → IA.");
		}
		if (isBlank(config.getProjectId()) || isBlank(config.getLocation()) || isBlank(config.getModel())
				|| isBlank(config.getServiceAccountJsonEnc())) {
			throw new BusinessException(
					"Configuração do Vertex incompleta: informe projeto, região, modelo e o Service Account em Configurações → IA.");
		}
		return config;
	}

	/** Monta o prompt final = template/regras (prePrompt) + título + descrição + instrução extra. */
	private String buildPrompt(String prePrompt, String title, String description, String extra) {
		String template = (prePrompt == null || prePrompt.isBlank())
				? "Você é um copywriter do Ateliê Filhos de Aruanda. Gere um título otimizado (SEO) e melhore a descrição,"
						+ " mantendo o tom da marca e a estrutura padrão."
				: prePrompt;
		StringBuilder builder = new StringBuilder(template);
		builder.append("\n\nTítulo atual: ").append(title);
		builder.append("\n\nDescrição atual (texto; MANTENHA os marcadores [[IMAGEM_n]] exatamente como estão):\n")
				.append(description);
		if (!extra.isBlank()) {
			builder.append("\n\nInstrução extra para esta geração: ").append(extra);
		}
		builder.append("\n\nResponda em JSON com as chaves 'title' e 'description'. Na 'description', preserve todos"
				+ " os marcadores [[IMAGEM_n]] recebidos, sem removê-los nem renomeá-los.");
		return builder.toString();
	}

	/** Monta o corpo da request Gemini (texto + imagem inline) com saída estruturada e teto de tokens. */
	private Map<String, Object> buildRequestBody(String prompt, String imageBase64) {
		List<Object> parts = new ArrayList<>();
		parts.add(Map.of("text", prompt));

		String resizedImage = resizeImage(imageBase64);
		if (resizedImage != null) {
			parts.add(Map.of("inlineData", Map.of("mimeType", "image/webp", "data", resizedImage)));
		}

		Map<String, Object> responseSchema = Map.of("type", "OBJECT", "properties",
				Map.of("title", Map.of("type", "STRING"), "description", Map.of("type", "STRING")), "required",
				List.of("title", "description"));

		Map<String, Object> generationConfig = Map.of("responseMimeType", "application/json", "responseSchema",
				responseSchema, "maxOutputTokens", MAX_OUTPUT_TOKENS, "temperature", 0.7);

		return Map.of("contents", List.of(Map.of("role", "user", "parts", parts)), "generationConfig",
				generationConfig);
	}

	/**
	 * Redimensiona a imagem (≤ {@value #MAX_IMAGE_SIDE}px no maior lado) e recomprime
	 * em WebP para reduzir o payload; se já couber, mantém. Retorna base64 ou null.
	 */
	private String resizeImage(String imageBase64) {
		if (imageBase64 == null || imageBase64.isBlank()) {
			return null;
		}
		try {
			byte[] decoded = Base64.getDecoder().decode(imageBase64);
			ImmutableImage image = ImmutableImage.loader().fromBytes(decoded);
			ImmutableImage bounded = (image.width > MAX_IMAGE_SIDE || image.height > MAX_IMAGE_SIDE)
					? image.bound(MAX_IMAGE_SIDE, MAX_IMAGE_SIDE)
					: image;
			byte[] webp = bounded.forWriter(webpWriter).bytes();
			return Base64.getEncoder().encodeToString(webp);
		} catch (Exception exception) {
			log.warn("Falha ao processar a imagem para a IA; seguindo apenas com texto. Causa: {}",
					exception.getMessage());
			return null;
		}
	}

	/** Chama o Vertex e extrai {title, description} do JSON estruturado retornado. */
	private GeneratedContent callVertex(String url, String accessToken, Map<String, Object> requestBody) {
		try {
			String responseRaw = restClient.post().uri(url).header("Authorization", "Bearer " + accessToken)
					.contentType(MediaType.APPLICATION_JSON).body(requestBody).retrieve().body(String.class);
			return parseVertexResponse(responseRaw);
		} catch (BusinessException businessException) {
			throw businessException;
		} catch (Exception exception) {
			log.error("Erro ao chamar o Vertex AI", exception);
			throw new BusinessException("Falha ao gerar conteúdo via Vertex: " + exception.getMessage());
		}
	}

	/**
	 * Extrai o JSON estruturado {title, description} da resposta crua do Vertex.
	 * Package-private para teste direto sem HTTP.
	 *
	 * @param responseRaw corpo cru da resposta do Vertex.
	 * @return conteúdo gerado.
	 */
	GeneratedContent parseVertexResponse(String responseRaw) {
		try {
			JsonNode root = objectMapper.readTree(responseRaw);
			String generatedJson = root.path("candidates").path(0).path("content").path("parts").path(0).path("text")
					.asText();
			if (generatedJson == null || generatedJson.isBlank()) {
				throw new BusinessException("A IA não retornou conteúdo. Tente novamente.");
			}
			JsonNode result = objectMapper.readTree(generatedJson);
			String title = result.path("title").asText(null);
			String description = result.path("description").asText(null);
			if (description == null || description.isBlank()) {
				throw new BusinessException("A IA retornou uma descrição vazia. Tente novamente.");
			}
			return new GeneratedContent(title, description);
		} catch (BusinessException businessException) {
			throw businessException;
		} catch (Exception exception) {
			throw new BusinessException("Resposta da IA em formato inesperado.");
		}
	}

	private boolean isBlank(String value) {
		return value == null || value.isBlank();
	}
}
