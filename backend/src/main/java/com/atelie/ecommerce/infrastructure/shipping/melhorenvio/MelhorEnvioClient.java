package com.atelie.ecommerce.infrastructure.shipping.melhorenvio;

import java.util.List;
import java.util.Map;

import org.apache.hc.client5.http.classic.HttpClient;
import org.apache.hc.client5.http.config.RequestConfig;
import org.apache.hc.client5.http.impl.classic.HttpClientBuilder;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.MediaType;
import org.springframework.http.client.HttpComponentsClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import com.fasterxml.jackson.core.type.TypeReference;

@Component
public class MelhorEnvioClient {

	private static final Logger log = LoggerFactory.getLogger(MelhorEnvioClient.class);
	private final RestClient restClient;

	private static final String USER_AGENT = "AtelieFilhosDeAruanda/1.0 (contato@filhosdearuanda.com.br)";

	/**
	 * Usa Apache HttpClient 5 configurado para o perfil mínimo aceito pelo WAF
	 * do Melhor Envio: sem {@code Expect: 100-continue} (que o JDK HttpClient
	 * default emite e dispara E-WAF-0005). O JDK HttpClient default é bloqueado
	 * pela proteção anti-bot da API pública (retorna 403 mesmo com token,
	 * User-Agent e payload corretos).
	 *
	 * @param restClientBuilder injetado pelo Spring (configuração base preservada);
	 *                          sobrescrevemos apenas o requestFactory.
	 */
	public MelhorEnvioClient(RestClient.Builder restClientBuilder) {
		RequestConfig requestConfig = RequestConfig.custom().setExpectContinueEnabled(false).build();
		HttpClient httpClient = HttpClientBuilder.create().disableContentCompression()
				.setDefaultRequestConfig(requestConfig).build();
		this.restClient = restClientBuilder.requestFactory(new HttpComponentsClientHttpRequestFactory(httpClient))
				.build();
	}

	private static final ParameterizedTypeReference<List<Map<String, Object>>> LIST_MAP_TYPE = new ParameterizedTypeReference<>() {
	};

	public List<Map<String, Object>> calculate(String baseUrl, String token, Map<String, Object> payload) {
		return restClient.post().uri(baseUrl + "/api/v2/me/shipment/calculate")
				.header("Authorization", "Bearer " + token).header("Accept", "application/json")
				.header("User-Agent", USER_AGENT).contentType(MediaType.APPLICATION_JSON).body(payload)
				.exchange((request, response) -> {
					byte[] bodyBytes = response.getBody().readAllBytes();
					String responseBody = new String(bodyBytes);

					if (response.getStatusCode().isError()) {
						log.warn("[DEBUG] Melhor Envio API Error: Status={} Body={}", response.getStatusCode(),
								responseBody);
						throw new RuntimeException(
								"Melhor Envio API Error: " + response.getStatusCode() + " - " + responseBody);
					}

					log.info("[DEBUG] Resposta bruta do Melhor Envio: {}", responseBody);

					com.fasterxml.jackson.databind.ObjectMapper mapper = new com.fasterxml.jackson.databind.ObjectMapper();
					return mapper.readValue(responseBody, new TypeReference<List<Map<String, Object>>>() {
					});
				});
	}

	private static final ParameterizedTypeReference<Map<String, Object>> MAP_TYPE = new ParameterizedTypeReference<>() {
	};

	public Map<String, Object> addToCart(String baseUrl, String token, Map<String, Object> payload) {
		return restClient.post().uri(baseUrl + "/api/v2/me/cart").header("Authorization", "Bearer " + token)
				.header("Accept", "application/json").header("User-Agent", USER_AGENT)
				.contentType(MediaType.APPLICATION_JSON).body(payload).retrieve().body(MAP_TYPE);
	}

	public Map<String, Object> checkout(String baseUrl, String token, Map<String, Object> payload) {
		return restClient.post().uri(baseUrl + "/api/v2/me/shipment/checkout")
				.header("Authorization", "Bearer " + token).header("Accept", "application/json")
				.header("User-Agent", USER_AGENT).contentType(MediaType.APPLICATION_JSON).body(payload).retrieve()
				.body(MAP_TYPE);
	}

	public Map<String, Object> generatePrint(String baseUrl, String token, Map<String, Object> payload) {
		return restClient.post().uri(baseUrl + "/api/v2/me/shipment/print").header("Authorization", "Bearer " + token)
				.header("Accept", "application/json").header("User-Agent", USER_AGENT)
				.contentType(MediaType.APPLICATION_JSON).body(payload).retrieve().body(MAP_TYPE);
	}

	public Map<String, Object> refreshToken(String baseUrl, String clientId, String clientSecret, String refreshToken) {
		Map<String, String> payload = Map.of("grant_type", "refresh_token", "client_id", clientId, "client_secret",
				clientSecret, "refresh_token", refreshToken);

		return restClient.post().uri(baseUrl + "/oauth/token").header("User-Agent", USER_AGENT)
				.contentType(MediaType.APPLICATION_JSON).body(payload).retrieve().body(MAP_TYPE);
	}
}
