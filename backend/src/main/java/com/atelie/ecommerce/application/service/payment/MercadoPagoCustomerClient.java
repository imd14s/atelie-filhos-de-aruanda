package com.atelie.ecommerce.application.service.payment;

import com.atelie.ecommerce.domain.service.port.ServiceProviderConfigGateway;
import com.atelie.ecommerce.domain.auth.UserRepository;
import com.atelie.ecommerce.domain.auth.model.User;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.env.Environment;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

import java.util.*;

/**
 * Client para gerenciar Customers na API do Mercado Pago.
 */
@Service
public class MercadoPagoCustomerClient {

    private static final Logger log = LoggerFactory.getLogger(MercadoPagoCustomerClient.class);

    private final RestClient restClient;
    private final Environment env;
    private final UserRepository userRepository;
    private final ServiceProviderConfigGateway configGateway;
    private final ObjectMapper objectMapper;

    public MercadoPagoCustomerClient(
            Environment env,
            UserRepository userRepository,
            ServiceProviderConfigGateway configGateway,
            ObjectMapper objectMapper,
            RestClient.Builder restClientBuilder) {
        this.env = env;
        this.userRepository = userRepository;
        this.configGateway = configGateway;
        this.objectMapper = objectMapper;

        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(5000);
        factory.setReadTimeout(15000);

        this.restClient = restClientBuilder
                .requestFactory(factory)
                .build();
    }

    protected RestClient getRestClient() {
        return this.restClient;
    }

    public String getOrCreateCustomerId(UUID userId) {
        if (userId == null) return null;
        return userRepository.findById(userId).map(this::getOrCreateCustomerId).orElse(null);
    }

    public String getOrCreateCustomerId(User user) {
        if (user.getMpCustomerId() != null && !user.getMpCustomerId().isBlank()) {
            return user.getMpCustomerId();
        }

        String accessToken = getAccessToken();
        if (accessToken == null) return null;
        String baseUrl = getBaseUrl();

        // Tenta buscar por email
        try {
            JsonNode response = getRestClient().get()
                    .uri(baseUrl + "/v1/customers/search?email=" + user.getEmail())
                    .headers(h -> h.setBearerAuth(accessToken))
                    .retrieve()
                    .body(JsonNode.class);
            
            if (response != null && response.has("results") && response.get("results").isArray() && response.get("results").size() > 0) {
                JsonNode results = response.get("results");
                if (results.get(0).has("id")) {
                    String customerId = results.get(0).get("id").asText();
                    user.setMpCustomerId(customerId);
                    userRepository.save(user);
                    return customerId;
                }
            }
        } catch (Exception e) {
            log.warn("[MpCustomer] Busca falhou: {}", e.getMessage());
        }

        // Cria novo customer
        try {
            Map<String, Object> body = new HashMap<>();
            body.put("email", user.getEmail());
            String name = user.getName() != null ? user.getName() : "Customer";
            String[] nameParts = name.split(" ");
            body.put("first_name", nameParts[0]);
            if (nameParts.length > 1) body.put("last_name", nameParts[nameParts.length - 1]);

            JsonNode createResponse = getRestClient().post()
                    .uri(baseUrl + "/v1/customers")
                    .headers(h -> h.setBearerAuth(accessToken))
                    .body(body)
                    .retrieve()
                    .body(JsonNode.class);

            if (createResponse != null && createResponse.has("id")) {
                String customerId = createResponse.get("id").asText();
                user.setMpCustomerId(customerId);
                userRepository.save(user);
                return customerId;
            }
        } catch (Exception e) {
            log.error("[MpCustomer] Erro ao criar: {}", e.getMessage());
        }

        return null;
    }

    public List<Map<String, Object>> listCards(String customerId) {
        if (customerId == null || customerId.isBlank()) return Collections.emptyList();
        String accessToken = getAccessToken();
        if (accessToken == null) return Collections.emptyList();

        try {
            JsonNode response = getRestClient().get()
                    .uri(getBaseUrl() + "/v1/customers/" + customerId + "/cards")
                    .headers(h -> h.setBearerAuth(accessToken))
                    .retrieve()
                    .body(JsonNode.class);
            
            if (response != null) {
                return objectMapper.convertValue(response, new TypeReference<List<Map<String, Object>>>() {});
            }
        } catch (Exception e) {
            log.error("[MpCustomer] Erro ao listar cartoes: {}", e.getMessage());
        }
        return Collections.emptyList();
    }

    public Map<String, Object> saveCard(String customerId, String cardToken) {
        String accessToken = getAccessToken();
        if (accessToken == null) return Map.of("error", "CONFIG_MISSING");

        try {
            JsonNode response = getRestClient().post()
                    .uri(getBaseUrl() + "/v1/customers/" + customerId + "/cards")
                    .headers(h -> h.setBearerAuth(accessToken))
                    .body(Map.of("token", cardToken))
                    .retrieve()
                    .body(JsonNode.class);
            return objectMapper.convertValue(response, new TypeReference<Map<String, Object>>() {});
        } catch (RestClientResponseException e) {
            String responseBody = e.getResponseBodyAsString();
            log.error("[MpCustomer] Erro Mercado Pago (SaveCard): {} - {}", e.getStatusCode(), responseBody);
            try {
                Map<String, Object> errorBody = objectMapper.readValue(responseBody, new TypeReference<Map<String, Object>>() {});
                errorBody.put("error", true);
                
                // Captura a mensagem amigável se disponível nas 'cause' do MP
                if (errorBody.containsKey("cause") && errorBody.get("cause") instanceof List) {
                    List<?> causes = (List<?>) errorBody.get("cause");
                    if (!causes.isEmpty() && causes.get(0) instanceof Map) {
                        Map<?, ?> firstCause = (Map<?, ?>) causes.get(0);
                        if (firstCause.containsKey("description")) {
                            errorBody.put("message", firstCause.get("description"));
                        }
                    }
                }
                
                if (!errorBody.containsKey("message")) {
                    errorBody.put("message", "O Mercado Pago não pôde validar este cartão. Verifique os dados.");
                }
                
                return errorBody;
            } catch (Exception ex) {
                return Map.of("error", true, "message", "Erro na comunicação com o provedor de pagamento.");
            }
        } catch (Exception e) {
            log.error("[MpCustomer] Erro ao salvar cartao: {}", e.getMessage());
            return Map.of("error", true, "message", e.getMessage());
        }
    }

    public String createCardToken(String customerId, String cardId, String securityCode) {
        if (customerId == null || cardId == null) return null;
        String accessToken = getAccessToken();
        if (accessToken == null) return null;

        try {
            Map<String, Object> body = new HashMap<>();
            body.put("card_id", cardId);
            
            if (securityCode != null && !securityCode.isBlank()) {
                body.put("security_code", securityCode);
            }

            log.info("[MpCustomer] Solicitando token de cartão para cardId: {}", cardId);
            
            JsonNode response = getRestClient().post()
                    .uri(getBaseUrl() + "/v1/card_tokens")
                    .headers(h -> h.setBearerAuth(accessToken))
                    .body(body)
                    .retrieve()
                    .onStatus(status -> status.is4xxClientError() || status.is5xxServerError(), (req, res) -> {
                        String errorBody = new String(res.getBody().readAllBytes());
                        log.error("[MpCustomer] Erro na API do Mercado Pago (Tokenização): {} - {}", res.getStatusCode(), errorBody);
                    })
                    .body(JsonNode.class);

            if (response != null && response.has("id")) {
                return response.get("id").asText();
            } else {
                log.warn("[MpCustomer] Resposta da API sem 'id': {}", response);
            }
        } catch (Exception e) {
            log.error("[MpCustomer] Erro ao criar token de cartao salvo: {}", e.getMessage());
        }
        return null;
    }

    public void saveCardByEmail(String email, String cardToken) {
        userRepository.findByEmail(email).ifPresent(user -> {
            String customerId = getOrCreateCustomerId(user);
            if (customerId != null) saveCard(customerId, cardToken);
        });
    }

    public void deleteCard(String customerId, String cardId) {
        String accessToken = getAccessToken();
        if (accessToken == null) return;
        try {
            getRestClient().delete()
                    .uri(getBaseUrl() + "/v1/customers/" + customerId + "/cards/" + cardId)
                    .headers(h -> h.setBearerAuth(accessToken))
                    .retrieve()
                    .toBodilessEntity();
        } catch (Exception e) {
            log.error("[MpCustomer] Erro ao deletar: {}", e.getMessage());
        }
    }

    private String getAccessToken() {
        try {
            Optional<String> configJson = configGateway.findConfigJson("MERCADO_PAGO", "PRODUCTION");
            if (configJson.isPresent()) {
                JsonNode root = objectMapper.readTree(configJson.get());
                
                // 1. Detecta o modo (sandbox ou production) do toggle do Dashboard
                String mode = root.path("mode").asText("production").toLowerCase();
                
                // 2. Seleciona as credenciais baseadas no ambiente
                JsonNode credentials;
                if ("sandbox".equals(mode)) {
                    credentials = root.path("test_credentials");
                } else {
                    credentials = root.path("production_credentials");
                }

                // 3. Fallback para chaves legado se as novas pastas estiverem vazias
                if (credentials.isMissingNode() || credentials.path("accessToken").isMissingNode() || credentials.path("accessToken").asText().isBlank()) {
                    credentials = root.path("credentials");
                }

                String token = credentials.path("accessToken").asText(null);
                if (token != null && !token.isBlank()) {
                    String masked = token.length() > 10 ? token.substring(0, 10) + "..." : "***";
                    log.info("[MP-CONFIG] Usando credenciais de {}. Token: {}", mode.toUpperCase(), masked);
                    return token;
                }
                
                log.warn("[MP-CONFIG] Nenhum Access Token configurado para o modo {}", mode);
            }
        } catch (Exception e) {
            log.error("[MP-CONFIG] Erro ao carregar chaves do Mercado Pago do banco", e);
        }
        return null;
    }

    private String getBaseUrl() {
        return env.getProperty("MP_API_URL", "https://api.mercadopago.com");
    }
}
