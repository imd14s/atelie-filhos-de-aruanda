package com.atelie.ecommerce.infrastructure.shipping.melhorenvio;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
 
import java.util.List;
import java.util.Map;
 
@Component
public class MelhorEnvioClient {
 
    private static final Logger log = LoggerFactory.getLogger(MelhorEnvioClient.class);
    private final RestClient restClient;

    private static final String USER_AGENT = "AtelieFilhosDeAruanda/1.0 (contato@filhosdearuanda.com.br)";

    public MelhorEnvioClient(RestClient.Builder restClientBuilder) {
        this.restClient = restClientBuilder.build();
    }

    public List<Map<String, Object>> calculate(String baseUrl, String token, Map<String, Object> payload) {
        return restClient.post()
                .uri(baseUrl + "/api/v2/me/shipment/calculate")
                .header("Authorization", "Bearer " + token)
                .header("Accept", "application/json")
                .header("User-Agent", USER_AGENT)
                .contentType(MediaType.APPLICATION_JSON)
                .body(payload)
                .exchange((request, response) -> {
                    byte[] bodyBytes = response.getBody().readAllBytes();
                    String responseBody = new String(bodyBytes);
                    
                    if (response.getStatusCode().isError()) {
                        log.warn("[DEBUG] Melhor Envio API Error: Status={} Body={}", response.getStatusCode(), responseBody);
                        throw new RuntimeException("Melhor Envio API Error: " + response.getStatusCode() + " - " + responseBody);
                    }
                    
                    log.info("[DEBUG] Resposta bruta do Melhor Envio: {}", responseBody);
                    
                    com.fasterxml.jackson.databind.ObjectMapper mapper = new com.fasterxml.jackson.databind.ObjectMapper();
                    return mapper.readValue(responseBody, new com.fasterxml.jackson.core.type.TypeReference<List<Map<String, Object>>>() {});
                });
    }

    public Map<String, Object> addToCart(String baseUrl, String token, Map<String, Object> payload) {
        return restClient.post()
                .uri(baseUrl + "/api/v2/me/cart")
                .header("Authorization", "Bearer " + token)
                .header("Accept", "application/json")
                .header("User-Agent", USER_AGENT)
                .contentType(MediaType.APPLICATION_JSON)
                .body(payload)
                .retrieve()
                .body(new org.springframework.core.ParameterizedTypeReference<Map<String, Object>>() {
                });
    }

    public Map<String, Object> checkout(String baseUrl, String token, Map<String, Object> payload) {
        return restClient.post()
                .uri(baseUrl + "/api/v2/me/shipment/checkout")
                .header("Authorization", "Bearer " + token)
                .header("Accept", "application/json")
                .header("User-Agent", USER_AGENT)
                .contentType(MediaType.APPLICATION_JSON)
                .body(payload)
                .retrieve()
                .body(new org.springframework.core.ParameterizedTypeReference<Map<String, Object>>() {
                });
    }

    public Map<String, Object> generatePrint(String baseUrl, String token, Map<String, Object> payload) {
        return restClient.post()
                .uri(baseUrl + "/api/v2/me/shipment/print")
                .header("Authorization", "Bearer " + token)
                .header("Accept", "application/json")
                .header("User-Agent", USER_AGENT)
                .contentType(MediaType.APPLICATION_JSON)
                .body(payload)
                .retrieve()
                .body(new org.springframework.core.ParameterizedTypeReference<Map<String, Object>>() {
                });
    }

    public Map<String, Object> refreshToken(String baseUrl, String clientId, String clientSecret, String refreshToken) {
        Map<String, String> payload = Map.of(
                "grant_type", "refresh_token",
                "client_id", clientId,
                "client_secret", clientSecret,
                "refresh_token", refreshToken
        );

        return restClient.post()
                .uri(baseUrl + "/oauth/token")
                .header("User-Agent", USER_AGENT)
                .contentType(MediaType.APPLICATION_JSON)
                .body(payload)
                .retrieve()
                .body(new org.springframework.core.ParameterizedTypeReference<Map<String, Object>>() {});
    }
}
