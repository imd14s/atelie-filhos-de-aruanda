package com.atelie.ecommerce.infrastructure.shipping.melhorenvio;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;

@Component
public class MelhorEnvioClient {

	private static final Logger log = LoggerFactory.getLogger(MelhorEnvioClient.class);
	private static final ObjectMapper MAPPER = new ObjectMapper();

	private static final String USER_AGENT = "AtelieFilhosDeAruanda/1.0 (mundodearuanda@gmail.com)";
	private static final String CURL_BINARY = "curl";
	private static final long REQUEST_TIMEOUT_SECONDS = 30L;

	/**
	 * Cliente HTTP do Melhor Envio implementado via {@code curl} (binário do
	 * sistema) executado como subprocesso.
	 *
	 * <p>Motivação: o WAF público do Melhor Envio bloqueia qualquer cliente HTTP
	 * Java testado (JDK HttpClient, Apache HttpClient 5, HttpURLConnection) —
	 * mesmo com Conscrypt como provider TLS e HTTP/1.1 forçado, o retorno é
	 * sempre HTTP 403 / E-WAF-0005. O mesmo request feito pelo binário
	 * {@code curl} com OpenSSL no mesmo container, mesma IP, mesmos headers e
	 * mesmo token retorna 200 com a lista de transportadoras. Como a doc
	 * oficial não documenta a restrição e o WAF não responde a contato direto
	 * em tempo hábil, a saída prática é delegar o transporte HTTP ao curl.
	 *
	 * <p>Requisito de runtime: o container precisa ter o binário {@code curl}
	 * instalado (já presente na imagem {@code eclipse-temurin:21-jre}
	 * Debian-based).
	 */
	public MelhorEnvioClient() {
		log.info("[ME-CLIENT] MelhorEnvioClient usando subprocesso curl como transporte HTTP.");
	}

	public List<Map<String, Object>> calculate(String baseUrl, String token, Map<String, Object> payload) {
		String responseBody = curlPost(baseUrl + "/api/v2/me/shipment/calculate", token, payload);
		try {
			return MAPPER.readValue(responseBody, new TypeReference<List<Map<String, Object>>>() {
			});
		} catch (Exception parseError) {
			throw new RuntimeException("Falha ao parsear resposta do Melhor Envio (calculate): " + parseError.getMessage(),
					parseError);
		}
	}

	public Map<String, Object> addToCart(String baseUrl, String token, Map<String, Object> payload) {
		return parseMap(curlPost(baseUrl + "/api/v2/me/cart", token, payload), "addToCart");
	}

	/**
	 * POST /api/v2/me/cart/reverse — Adiciona logística reversa ao carrinho.
	 * Payload difere do addToCart: requer new_sender_mail, new_sender_phone,
	 * e usa "package" em vez de "volumes".
	 */
	public Map<String, Object> addReverseToCart(String baseUrl, String token, Map<String, Object> payload) {
		return parseMap(curlPost(baseUrl + "/api/v2/me/cart/reverse", token, payload), "addReverseToCart");
	}

	/**
	 * GET /api/v2/me/shipment/companies — Lista transportadoras disponíveis.
	 */
	public List<Map<String, Object>> getCompanies(String baseUrl, String token) {
		String responseBody = curlGet(baseUrl + "/api/v2/me/shipment/companies", token);
		try {
			return MAPPER.readValue(responseBody, new TypeReference<List<Map<String, Object>>>() {});
		} catch (Exception parseError) {
			throw new RuntimeException(
					"Falha ao parsear resposta do Melhor Envio (getCompanies): " + parseError.getMessage(), parseError);
		}
	}

	public Map<String, Object> checkout(String baseUrl, String token, Map<String, Object> payload) {
		return parseMap(curlPost(baseUrl + "/api/v2/me/shipment/checkout", token, payload), "checkout");
	}

	public Map<String, Object> generatePrint(String baseUrl, String token, Map<String, Object> payload) {
		return parseMap(curlPost(baseUrl + "/api/v2/me/shipment/print", token, payload), "generatePrint");
	}

	/**
	 * POST /api/v2/me/shipment/generate — Gera a etiqueta após checkout.
	 * Etiqueta gerada tem validade de 20 dias.
	 */
	public Map<String, Object> generate(String baseUrl, String token, Map<String, Object> payload) {
		return parseMap(curlPost(baseUrl + "/api/v2/me/shipment/generate", token, payload), "generate");
	}

	/**
	 * GET /api/v2/me/orders/{id} — Retorna informações completas da etiqueta,
	 * incluindo tracking code, status, protocolo.
	 */
	public Map<String, Object> getOrderInfo(String baseUrl, String token, String orderId) {
		return parseMap(curlGet(baseUrl + "/api/v2/me/orders/" + orderId, token), "getOrderInfo");
	}

	/**
	 * POST /api/v2/me/shipment/tracking — Retorna o status do ciclo de vida
	 * das etiquetas (tracking da transportadora).
	 */
	public Map<String, Object> getTracking(String baseUrl, String token, Map<String, Object> payload) {
		return parseMap(curlPost(baseUrl + "/api/v2/me/shipment/tracking", token, payload), "getTracking");
	}

	/**
	 * GET /api/v2/me/balance — Retorna o saldo da carteira Melhor Envio.
	 */
	public Map<String, Object> getBalance(String baseUrl, String token) {
		return parseMap(curlGet(baseUrl + "/api/v2/me/balance", token), "getBalance");
	}

	/**
	 * GET /api/v2/me/imprimir/{format}/{id} — Retorna o arquivo da etiqueta
	 * no formato solicitado (pdf, zpl, jpeg).
	 */
	public String printFile(String baseUrl, String token, String format, String orderId) {
		return curlGet(baseUrl + "/api/v2/me/imprimir/" + format + "/" + orderId, token);
	}

	/**
	 * POST /api/v2/me/shipment/preview — Retorna a URL de pré-visualização da etiqueta.
	 */
	public Map<String, Object> preview(String baseUrl, String token, Map<String, Object> payload) {
		return parseMap(curlPost(baseUrl + "/api/v2/me/shipment/preview", token, payload), "preview");
	}

	/**
	 * POST /api/v2/me/shipment/cancel — Cancela uma etiqueta.
	 */
	public Map<String, Object> cancel(String baseUrl, String token, Map<String, Object> payload) {
		return parseMap(curlPost(baseUrl + "/api/v2/me/shipment/cancel", token, payload), "cancel");
	}

	/**
	 * POST /api/v2/me/shipment/cancellable — Verifica se uma etiqueta pode ser cancelada.
	 */
	public Map<String, Object> cancellable(String baseUrl, String token, Map<String, Object> payload) {
		return parseMap(curlPost(baseUrl + "/api/v2/me/shipment/cancellable", token, payload), "cancellable");
	}

	/**
	 * GET /api/v2/me/orders/search — Busca etiquetas por query.
	 */
	public Map<String, Object> search(String baseUrl, String token, String query) {
		return parseMap(curlGet(baseUrl + "/api/v2/me/orders/search?q=" + query, token), "search");
	}

	/**
	 * GET /api/v2/me — Retorna dados de cadastro do usuário no Melhor Envio
	 * (nome, email, CPF/CNPJ, telefone, etc).
	 */
	public Map<String, Object> getUserInfo(String baseUrl, String token) {
		return parseMap(curlGet(baseUrl + "/api/v2/me", token), "getUserInfo");
	}

	/**
	 * GET /api/v2/me/addresses — Retorna lista de endereços cadastrados
	 * pelo usuário no Melhor Envio.
	 */
	/**
	 * GET /api/v2/me/addresses — Retorna lista de endereços cadastrados
	 * pelo usuário no Melhor Envio.
	 *
	 * <p>A API retorna uma resposta paginada: {@code {"data": [...], "total": N}}.
	 * Extraímos o array {@code data} para manter compatibilidade com o caller.
	 */
	public List<Map<String, Object>> getUserAddresses(String baseUrl, String token) {
		String responseBody = curlGet(baseUrl + "/api/v2/me/addresses", token);
		try {
			Map<String, Object> pageResponse = MAPPER.readValue(responseBody,
					new TypeReference<Map<String, Object>>() {});
			Object rawData = pageResponse.get("data");
			if (rawData instanceof List rawList) {
				List<Map<String, Object>> result = new java.util.ArrayList<>();
				for (Object item : rawList) {
					if (item instanceof Map itemMap) {
						@SuppressWarnings("unchecked")
						Map<String, Object> typed = (Map<String, Object>) itemMap;
						result.add(typed);
					}
				}
				return result;
			}
			return java.util.Collections.emptyList();
		} catch (Exception parseError) {
			throw new RuntimeException(
					"Falha ao parsear resposta do Melhor Envio (getUserAddresses): " + parseError.getMessage(),
					parseError);
		}
	}

	/**
	 * GET /api/v2/me/imprimir/dace/{format}/{orderId} — Retorna o DACE
	 * (Documento Auxiliar de Conhecimento de Embarque).
	 */
	public String printDace(String baseUrl, String token, String format, String orderId) {
		return curlGet(baseUrl + "/api/v2/me/imprimir/dace/" + format + "/" + orderId, token);
	}

	public Map<String, Object> refreshToken(String baseUrl, String clientId, String clientSecret, String refreshToken) {
		Map<String, String> payload = Map.of("grant_type", "refresh_token", "client_id", clientId, "client_secret",
				clientSecret, "refresh_token", refreshToken);
		// O endpoint /oauth/token não exige Bearer; passamos null como token.
		return parseMap(curlPost(baseUrl + "/oauth/token", null, payload), "refreshToken");
	}

	/**
	 * Executa um POST via {@code curl} retornando o body cru.
	 *
	 * <p>O exit code do curl é verificado, e qualquer status HTTP &gt;= 400 vira
	 * {@link RuntimeException} com o body completo da resposta — preservando o
	 * comportamento do antigo cliente baseado em {@code RestClient.exchange}.
	 *
	 * @param url     URL completa do endpoint Melhor Envio.
	 * @param token   token Bearer (pode ser {@code null} para endpoints não autenticados).
	 * @param payload mapa que será serializado como JSON no corpo da requisição.
	 * @return corpo da resposta como {@link String}.
	 */
	/**
	 * Executa um GET via {@code curl} retornando o body cru.
	 * Segue o mesmo padrão de curlPost, porém sem corpo e sem Content-Type JSON.
	 */
	private String curlGet(String url, String token) {
		ProcessBuilder builder = new ProcessBuilder(CURL_BINARY, "--silent", "--show-error", "--fail-with-body",
				"--max-time", String.valueOf(REQUEST_TIMEOUT_SECONDS), "--http1.1", "-X", "GET", url, "-H",
				"User-Agent: " + USER_AGENT, "-H", "Accept: application/json");
		if (token != null && !token.isBlank()) {
			builder.command().add("-H");
			builder.command().add("Authorization: Bearer " + token);
		}
		builder.redirectErrorStream(false);

		Process process;
		try {
			process = builder.start();
			process.getOutputStream().close();
		} catch (IOException ioError) {
			throw new RuntimeException("Falha ao iniciar curl (GET): " + ioError.getMessage(), ioError);
		}

		String stdout;
		String stderr;
		try {
			if (!process.waitFor(REQUEST_TIMEOUT_SECONDS + 5L, TimeUnit.SECONDS)) {
				process.destroyForcibly();
				throw new RuntimeException("Timeout aguardando curl GET para " + url);
			}
			stdout = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
			stderr = new String(process.getErrorStream().readAllBytes(), StandardCharsets.UTF_8);
		} catch (Exception waitError) {
			process.destroyForcibly();
			throw new RuntimeException("Falha lendo saída do curl GET: " + waitError.getMessage(), waitError);
		}

		int exit = process.exitValue();
		if (exit != 0) {
			String message = "Melhor Envio API Error (curl GET exit=" + exit + ") - " + stdout
					+ (stderr.isBlank() ? "" : " | stderr=" + stderr.trim());
			log.warn("[ME-CLIENT] {}", message);
			throw new RuntimeException(message);
		}

		return stdout;
	}

	private String curlPost(String url, String token, Object payload) {
		String body;
		try {
			body = MAPPER.writeValueAsString(payload);
		} catch (Exception serializationError) {
			throw new RuntimeException("Falha ao serializar payload para Melhor Envio: " + serializationError.getMessage(),
					serializationError);
		}

		ProcessBuilder builder = new ProcessBuilder(CURL_BINARY, "--silent", "--show-error", "--fail-with-body",
				"--max-time", String.valueOf(REQUEST_TIMEOUT_SECONDS), "--http1.1", "-X", "POST", url, "-H",
				"User-Agent: " + USER_AGENT, "-H", "Accept: application/json", "-H", "Content-Type: application/json",
				"--data-binary", "@-");
		if (token != null && !token.isBlank()) {
			builder.command().add("-H");
			builder.command().add("Authorization: Bearer " + token);
		}
		builder.redirectErrorStream(false);

		Process process;
		try {
			process = builder.start();
			process.getOutputStream().write(body.getBytes(StandardCharsets.UTF_8));
			process.getOutputStream().close();
		} catch (IOException ioError) {
			throw new RuntimeException("Falha ao iniciar curl: " + ioError.getMessage(), ioError);
		}

		String stdout;
		String stderr;
		try {
			if (!process.waitFor(REQUEST_TIMEOUT_SECONDS + 5L, TimeUnit.SECONDS)) {
				process.destroyForcibly();
				throw new RuntimeException("Timeout aguardando curl para " + url);
			}
			stdout = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
			stderr = new String(process.getErrorStream().readAllBytes(), StandardCharsets.UTF_8);
		} catch (Exception waitError) {
			process.destroyForcibly();
			throw new RuntimeException("Falha lendo saída do curl: " + waitError.getMessage(), waitError);
		}

		int exit = process.exitValue();
		// --fail-with-body retorna exit code != 0 para HTTP >= 400 mas ainda escreve o body em stdout.
		if (exit != 0) {
			String message = "Melhor Envio API Error (curl exit=" + exit + ") - " + stdout
					+ (stderr.isBlank() ? "" : " | stderr=" + stderr.trim());
			log.warn("[ME-CLIENT] {}", message);
			throw new RuntimeException(message);
		}

		return stdout;
	}

	/**
	 * Faz o parse do body retornado por {@link #curlPost} para um {@link Map}.
	 *
	 * @param responseBody body cru da resposta.
	 * @param operation    rótulo da operação para diagnóstico do erro.
	 * @return o JSON parseado como mapa.
	 */
	private Map<String, Object> parseMap(String responseBody, String operation) {
		try {
			return MAPPER.readValue(responseBody, new TypeReference<Map<String, Object>>() {
			});
		} catch (Exception parseError) {
			throw new RuntimeException(
					"Falha ao parsear resposta do Melhor Envio (" + operation + "): " + parseError.getMessage(),
					parseError);
		}
	}
}
