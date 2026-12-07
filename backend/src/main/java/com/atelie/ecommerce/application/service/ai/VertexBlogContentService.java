package com.atelie.ecommerce.application.service.ai;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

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
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

/**
 * Gera título e artigo de blog via Vertex AI (Gemini) a partir do título informado
 * pelo admin + um pré-prompt específico do blog ({@link AiConfig#getBlogPrePrompt()}).
 *
 * <p>Reusa a mesma configuração/credencial do Vertex de produto (linha "Gemini" no
 * DB, Service Account cifrado, token mintado dinamicamente). Diferenças em relação
 * ao serviço de produto: parte apenas do título (sem imagem) e devolve {title,
 * content}. O conteúdo atual (se houver) é enviado como TEXTO de referência (HTML
 * removido) e o título + artigo são reescritos do zero.
 */
@Slf4j
@Service
public class VertexBlogContentService {

	/** Teto de tokens de saída. Alto o bastante p/ um artigo longo + "thinking" do gemini-2.5. */
	private static final int MAX_OUTPUT_TOKENS = 8192;
	/** Tamanho máximo do trecho da resposta crua exposto em logs/erros (diagnóstico). */
	private static final int RESPONSE_SNIPPET_LIMIT = 1200;
	private static final String CONFIG_NAME = "Gemini";

	private final AiConfigService aiConfigService;
	private final VertexCredentialProvider credentialProvider;
	private final ObjectMapper objectMapper;
	private BrandIdentityService brandIdentityService;
	private final RestClient restClient = RestClient.builder().requestFactory(new SimpleClientHttpRequestFactory()).build();

	public VertexBlogContentService(AiConfigService aiConfigService, VertexCredentialProvider credentialProvider,
			ObjectMapper objectMapper) {
		this.aiConfigService = aiConfigService;
		this.credentialProvider = credentialProvider;
		this.objectMapper = objectMapper;
	}

	/** Conteúdo de blog gerado: título e artigo (com as imagens originais reinseridas). */
	public record GeneratedBlogContent(String title, String content) {
	}

	/**
	 * Gera/melhora o título e o artigo do blog.
	 *
	 * @param title          título atual informado pelo admin.
	 * @param content        conteúdo atual (HTML; pode conter `<img>`), opcional.
	 * @param instrucaoExtra instrução pontual opcional para esta geração.
	 * @return título e artigo gerados (reescritos do zero).
	 */
	public GeneratedBlogContent generate(String title, String content, String instrucaoExtra) {
		AiConfig config = resolveVertexConfig();
		String serviceAccountJson = aiConfigService.getDecryptedServiceAccountJson(config);
		String accessToken = credentialProvider.getAccessToken(serviceAccountJson);

		String safeTitle = AiPayloadLimiter.limitTitle(title);
		// Reescrita completa: enviamos só o TEXTO do conteúdo (HTML/imagens removidos)
		// como referência. Sem marcadores [[IMAGEM_n]] — o modelo não os preservava de
		// forma confiável (devolvia "[[IMAGEN_n]]" sem serventia).
		String safeContent = AiPayloadLimiter.limitDescription(AiPayloadLimiter.htmlToText(content));
		String safeExtra = AiPayloadLimiter.limitExtra(instrucaoExtra);

		String prompt = buildPrompt(config.getBlogPrePrompt(), safeTitle, safeContent, safeExtra);
		Map<String, Object> requestBody = buildRequestBody(prompt);

		String url = "https://" + config.getLocation() + "-aiplatform.googleapis.com/v1/projects/"
				+ config.getProjectId() + "/locations/" + config.getLocation() + "/publishers/google/models/"
				+ config.getModel() + ":generateContent";

		GeneratedBlogContent rawContent = callVertex(url, accessToken, requestBody);
		return new GeneratedBlogContent(rawContent.title(), ensureHtmlParagraphs(rawContent.content()));
	}

	/**
	 * Garante que o artigo seja HTML renderizável. Se a IA já devolveu tags de bloco,
	 * mantém; se veio texto puro (quebras só com {@code \n}), converte linhas em branco
	 * em parágrafos e quebras simples em {@code <br>} — senão o editor colapsaria tudo
	 * num bloco só.
	 *
	 * @param text artigo gerado pela IA.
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

	/** Lê e valida a configuração do Vertex no DB (mesma linha "Gemini" do produto). */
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
	 * Monta o prompt final = pré-prompt do blog + título e conteúdo atuais (referência)
	 * + instrução extra + regra de saída. Força a reescrita do título e do artigo do
	 * zero. Package-private para teste direto.
	 */
	String buildPrompt(String blogPrePrompt, String title, String content, String extra) {
		String template = (blogPrePrompt == null || blogPrePrompt.isBlank())
				? "Você é um redator do " + storeName() + ", especializado em Umbanda e Candomblé. A partir do"
						+ " título, escreva um título otimizado (SEO) e um artigo de blog completo, com tom respeitoso,"
						+ " acolhedor e fiel aos fundamentos litúrgicos."
				: blogPrePrompt;
		StringBuilder builder = new StringBuilder(template);
		builder.append("\n\nTítulo do artigo (referência): ").append(title);
		if (!content.isBlank()) {
			builder.append("\n\nConteúdo atual (referência):\n").append(content);
		}
		if (!extra.isBlank()) {
			builder.append("\n\nInstrução extra para esta geração: ").append(extra);
		}
		builder.append("\n\nReescreva SEMPRE o título do zero (otimizado para SEO, diferente do atual) e gere o artigo"
				+ " completo. Responda em JSON com as chaves 'title' e 'content'. O 'content' deve ser HTML simples para"
				+ " renderização direta: use <p> para parágrafos, <br> para quebras de linha, <strong> para títulos de"
				+ " seção e <ul><li> para listas. NÃO use Markdown nem crases.");
		return builder.toString();
	}

	/** Monta o corpo da request Gemini (só texto) com saída estruturada e teto de tokens. */
	private Map<String, Object> buildRequestBody(String prompt) {
		Map<String, Object> responseSchema = Map.of("type", "OBJECT", "properties",
				Map.of("title", Map.of("type", "STRING"), "content", Map.of("type", "STRING")), "required",
				List.of("title", "content"));

		Map<String, Object> generationConfig = Map.of("responseMimeType", "application/json", "responseSchema",
				responseSchema, "maxOutputTokens", MAX_OUTPUT_TOKENS, "temperature", 0.7);

		return Map.of("contents", List.of(Map.of("role", "user", "parts", List.of(Map.of("text", prompt)))),
				"generationConfig", generationConfig);
	}

	/** Chama o Vertex e extrai {title, content} do JSON estruturado retornado. */
	private GeneratedBlogContent callVertex(String url, String accessToken, Map<String, Object> requestBody) {
		String responseRaw;
		try {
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
	 * Extrai o JSON estruturado {title, content} da resposta crua do Vertex.
	 * Package-private para teste direto sem HTTP.
	 *
	 * @param responseRaw corpo cru da resposta do Vertex.
	 * @return conteúdo gerado.
	 */
	GeneratedBlogContent parseVertexResponse(String responseRaw) {
		JsonNode root;
		try {
			root = objectMapper.readTree(responseRaw);
		} catch (Exception exception) {
			log.error("Resposta do Vertex não é JSON válido. Corpo cru: {}", responseRaw);
			throw new BusinessException("Resposta da IA ilegível (não é JSON): " + snippet(responseRaw));
		}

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
				throw new BusinessException("A IA bloqueou a resposta por política (finishReason=" + finishReason
						+ "). Resposta: " + snippet(responseRaw));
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
		String content = result.path("content").asText(null);
		if (title == null || title.isBlank()) {
			log.error("IA retornou título vazio. Texto: {}", generatedJson);
			throw new BusinessException("A IA não retornou um título. Tente novamente. Resposta: " + snippet(generatedJson));
		}
		if (content == null || content.isBlank()) {
			log.error("IA retornou artigo vazio. Texto: {}", generatedJson);
			throw new BusinessException("A IA retornou um artigo vazio. Resposta: " + snippet(generatedJson));
		}
		return new GeneratedBlogContent(title, content);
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
