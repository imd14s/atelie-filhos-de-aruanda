package com.atelie.ecommerce.application.service.ai;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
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
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sksamuel.scrimage.ImmutableImage;
import com.sksamuel.scrimage.webp.WebpWriter;

/**
 * Gera e melhora título e descrição de produto via Vertex AI (Gemini), de forma
 * multimodal (imagem de capa + título + descrição). Aplica:
 * <ul>
 *   <li>aderência ao template via prompt + few-shot (AiConfig.prePrompt) + saída estruturada (responseSchema);</li>
 *   <li>reescrita completa de título e descrição (texto puro como referência, sem marcadores de imagem);</li>
 *   <li>limites de tamanho ({@link AiPayloadLimiter} + redimensionamento da imagem) para não estourar o modelo;</li>
 *   <li>autenticação via Service Account guardado no DB, com token mintado dinamicamente (rotação sem reboot).</li>
 * </ul>
 */
@Service
public class VertexProductContentService {

	private static final Logger log = LoggerFactory.getLogger(VertexProductContentService.class);

	private static final int MAX_IMAGE_SIDE = 1024;
	/** Teto de tokens de saída. Alto o bastante p/ descrição longa + "thinking" do gemini-2.5. */
	private static final int MAX_OUTPUT_TOKENS = 8192;
	/** Tamanho máximo do trecho da resposta crua exposto em logs/erros (diagnóstico). */
	private static final int RESPONSE_SNIPPET_LIMIT = 1200;
	private static final String CONFIG_NAME = "Gemini";

	private final AiConfigService aiConfigService;
	private final VertexCredentialProvider credentialProvider;
	private final ObjectMapper objectMapper;
	private BrandIdentityService brandIdentityService;
	private final RestClient restClient = RestClient.builder().requestFactory(new SimpleClientHttpRequestFactory()).build();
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

		String safeTitle = AiPayloadLimiter.limitTitle(title);
		// Reescrita completa: enviamos só o TEXTO da descrição (HTML/imagens removidos)
		// como referência. Sem marcadores [[IMAGEM_n]] — o modelo não os preservava de
		// forma confiável (devolvia "[[IMAGEN_n]]" sem serventia).
		String safeDescription = AiPayloadLimiter.limitDescription(AiPayloadLimiter.htmlToText(description));
		String safeExtra = AiPayloadLimiter.limitExtra(instrucaoExtra);

		String prompt = buildPrompt(config.getPrePrompt(), safeTitle, safeDescription, safeExtra);
		Map<String, Object> requestBody = buildRequestBody(prompt, imageBase64);

		String url = "https://" + config.getLocation() + "-aiplatform.googleapis.com/v1/projects/"
				+ config.getProjectId() + "/locations/" + config.getLocation() + "/publishers/google/models/"
				+ config.getModel() + ":generateContent";

		GeneratedContent rawContent = callVertex(url, accessToken, requestBody);
		return new GeneratedContent(rawContent.title(), ensureHtmlParagraphs(rawContent.description()));
	}

	/**
	 * Garante que a descrição seja HTML renderizável. Se a IA já devolveu tags de bloco
	 * ({@code <p>}, {@code <br>}, listas, títulos), mantém como está. Se veio texto puro
	 * (quebras só com {@code \n}), converte linhas em branco em parágrafos e quebras
	 * simples em {@code <br>} — senão o {@code dangerouslySetInnerHTML} da loja colapsaria
	 * tudo num bloco só.
	 *
	 * @param text descrição gerada pela IA.
	 * @return HTML com parágrafos/quebras preservados.
	 */
	String ensureHtmlParagraphs(String text) {
		if (text == null || text.isBlank()) {
			return text;
		}
		if (text.matches("(?is).*<(p|br|ul|ol|li|h[1-6]|div)\\b[^>]*>.*")) {
			return text;
		}
		StringBuilder html = new StringBuilder();
		for (String block : text.strip().split("\\n\\s*\\n")) {
			String paragraph = block.strip();
			if (!paragraph.isEmpty()) {
				html.append("<p>").append(paragraph.replace("\n", "<br>")).append("</p>");
			}
		}
		return html.length() == 0 ? text : html.toString();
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

	/**
	 * Monta o prompt final = template/regras (prePrompt) + título e descrição atuais
	 * (referência) + instrução extra + regra de saída. Força a reescrita do título e
	 * da descrição do zero. Package-private para teste direto.
	 */
	String buildPrompt(String prePrompt, String title, String description, String extra) {
		String template = (prePrompt == null || prePrompt.isBlank())
				? "Você é um copywriter do " + storeName() + ". Gere um título otimizado (SEO) e uma descrição"
						+ " completa, mantendo o tom da marca e a estrutura padrão."
				: prePrompt;
		StringBuilder builder = new StringBuilder(template);
		builder.append("\n\nTítulo atual (referência): ").append(title);
		if (!description.isBlank()) {
			builder.append("\n\nDescrição atual (referência):\n").append(description);
		}
		if (!extra.isBlank()) {
			builder.append("\n\nInstrução extra para esta geração: ").append(extra);
		}
		builder.append("\n\nReescreva SEMPRE o título do zero (otimizado para SEO, diferente do atual) e gere a"
				+ " descrição completa. Responda em JSON com as chaves 'title' e 'description'. A 'description' deve"
				+ " ser HTML simples para renderização direta: use <p> para parágrafos, <br> para quebras de linha,"
				+ " <strong> para títulos de seção e <ul><li> para listas. NÃO use Markdown nem crases.");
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
		String responseRaw;
		try {
			// exchange() dá acesso ao corpo cru SEMPRE (inclusive em 4xx/5xx), para diagnóstico.
			responseRaw = restClient.post().uri(url).header("Authorization", "Bearer " + accessToken)
					.contentType(MediaType.APPLICATION_JSON).body(requestBody).exchange((request, response) -> {
						String body = StreamUtils.copyToString(response.getBody(), StandardCharsets.UTF_8);
						if (response.getStatusCode().isError()) {
							log.error("Vertex HTTP {} — corpo cru: {}", response.getStatusCode().value(), body);
							throw new BusinessException("Vertex retornou HTTP " + response.getStatusCode().value()
									+ ". Resposta: " + snippet(body));
						}
						return body;
					});
		} catch (BusinessException businessException) {
			throw businessException;
		} catch (Exception exception) {
			log.error("Falha de comunicação com o Vertex AI", exception);
			throw new BusinessException("Falha ao comunicar com o Vertex: " + exception.getMessage());
		}
		return parseVertexResponse(responseRaw);
	}

	/**
	 * Extrai o JSON estruturado {title, description} da resposta crua do Vertex.
	 * Package-private para teste direto sem HTTP.
	 *
	 * @param responseRaw corpo cru da resposta do Vertex.
	 * @return conteúdo gerado.
	 */
	GeneratedContent parseVertexResponse(String responseRaw) {
		JsonNode root;
		try {
			root = objectMapper.readTree(responseRaw);
		} catch (Exception exception) {
			log.error("Resposta do Vertex não é JSON válido. Corpo cru: {}", responseRaw);
			throw new BusinessException("Resposta da IA ilegível (não é JSON): " + snippet(responseRaw));
		}

		// Envelope de erro estruturado do Vertex (ex.: modelo inexistente, permissão, cota).
		if (root.has("error")) {
			String message = root.path("error").path("message").asText("desconhecido");
			log.error("Vertex retornou erro estruturado. Corpo cru: {}", responseRaw);
			throw new BusinessException("Vertex recusou a requisição: " + message);
		}

		JsonNode candidate = root.path("candidates").path(0);
		String finishReason = candidate.path("finishReason").asText("");
		String generatedJson = candidate.path("content").path("parts").path(0).path("text").asText("");

		if (generatedJson.isBlank()) {
			log.error("Vertex não retornou texto (finishReason={}). Corpo cru: {}", finishReason, responseRaw);
			if ("MAX_TOKENS".equals(finishReason)) {
				throw new BusinessException("A IA esgotou o limite de tokens antes de gerar o texto "
						+ "(finishReason=MAX_TOKENS). Aumente o teto de saída ou reduza o prompt. Resposta: "
						+ snippet(responseRaw));
			}
			if ("SAFETY".equals(finishReason) || "PROHIBITED_CONTENT".equals(finishReason)
					|| "RECITATION".equals(finishReason)) {
				throw new BusinessException(
						"A IA bloqueou a resposta por política (finishReason=" + finishReason + "). Resposta: "
								+ snippet(responseRaw));
			}
			throw new BusinessException("A IA não retornou texto (finishReason=" + finishReason + "). Resposta: "
					+ snippet(responseRaw));
		}

		JsonNode result;
		try {
			result = objectMapper.readTree(generatedJson);
		} catch (Exception exception) {
			log.error("Texto gerado pela IA não é JSON (finishReason={}). Texto: {}", finishReason, generatedJson);
			throw new BusinessException("A IA respondeu fora do formato JSON esperado (finishReason=" + finishReason
					+ "): " + snippet(generatedJson));
		}

		String title = result.path("title").asText(null);
		String description = result.path("description").asText(null);
		if (title == null || title.isBlank()) {
			log.error("IA retornou título vazio. Texto: {}", generatedJson);
			throw new BusinessException("A IA não retornou um título. Tente novamente. Resposta: " + snippet(generatedJson));
		}
		if (description == null || description.isBlank()) {
			log.error("IA retornou descrição vazia. Texto: {}", generatedJson);
			throw new BusinessException("A IA retornou uma descrição vazia. Resposta: " + snippet(generatedJson));
		}
		return new GeneratedContent(title, description);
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
