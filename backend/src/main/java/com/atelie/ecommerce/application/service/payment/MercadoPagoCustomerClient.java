package com.atelie.ecommerce.application.service.payment;

import com.atelie.ecommerce.domain.service.port.ServiceProviderConfigGateway;
import com.atelie.ecommerce.infrastructure.persistence.auth.UserRepository;
import com.atelie.ecommerce.infrastructure.persistence.auth.entity.UserEntity;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.env.Environment;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

import java.util.*;

/**
 * Client para gerenciar Customers na API do Mercado Pago.
 * Um Customer MP é necessário para vincular cartões tokenizados.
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
            ObjectMapper objectMapper) {
        this.env = env;
        this.userRepository = userRepository;
        this.configGateway = configGateway;
        this.objectMapper = objectMapper;

        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(5000);
        factory.setReadTimeout(15000);

        this.restClient = RestClient.builder()
                .requestFactory(factory)
                .build();
    }

    /**
     * Busca ou cria um Customer no Mercado Pago para o usuário.
     * Salva o mpCustomerId no banco se for criado.
     */
    public String getOrCreateCustomerId(UserEntity user) {
        if (user.getMpCustomerId() != null && !user.getMpCustomerId().isBlank()) {
            return user.getMpCustomerId();
        }

        String accessToken = getAccessToken();
        if (accessToken == null) {
            log.warn("[MpCustomer] Access token não disponível. Verifique a configuração MERCADO_PAGO no Dashboard.");
            return null;
        }
        String baseUrl = getBaseUrl();
        log.info("[MpCustomer] getOrCreateCustomerId para: {}", user.getEmail());

        // Tenta buscar por email
        String searchUrl = baseUrl + "/v1/customers/search?email=" + user.getEmail();

        try {
            Map response = restClient.get()
                    .uri(searchUrl)
                    .headers(h -> h.addAll(buildHeaders(accessToken)))
                    .retrieve()
                    .body(Map.class);
            
            List<Map> results = (List<Map>) response.get("results");
            if (results != null && !results.isEmpty()) {
                String customerId = String.valueOf(results.get(0).get("id"));
                user.setMpCustomerId(customerId);
                userRepository.save(user);
                return customerId;
            }
        } catch (Exception e) {
            // Se busca falhou, tenta criar
        }

        // Cria novo customer
        String createUrl = baseUrl + "/v1/customers";
        Map<String, Object> body = new HashMap<>();
        body.put("email", user.getEmail());
        body.put("first_name", user.getName().split(" ")[0]);
        if (user.getName().contains(" ")) {
            body.put("last_name", user.getName().substring(user.getName().indexOf(' ') + 1));
        }

        try {
            Map createResponse = restClient.post()
                    .uri(createUrl)
                    .headers(h -> h.addAll(buildHeaders(accessToken)))
                    .body(body)
                    .retrieve()
                    .body(Map.class);

            if (createResponse != null) {
                String customerId = String.valueOf(createResponse.get("id"));
                user.setMpCustomerId(customerId);
                userRepository.save(user);
                return customerId;
            }
        } catch (Exception e) {
            log.error("[MpCustomer] Erro ao criar customer no Mercado Pago: {}", e.getMessage());
        }

        return null;
    }

    /**
     * Lista os cartões salvos de um Customer no Mercado Pago.
     */
    public List<Map<String, Object>> listCards(String customerId) {
        if (customerId == null || customerId.isBlank())
            return Collections.emptyList();
        String accessToken = getAccessToken();
        if (accessToken == null) {
            log.warn("[MpCustomer] Access token não disponível. Abortando listagem de cartões.");
            return Collections.emptyList();
        }
        String url = getBaseUrl() + "/v1/customers/" + customerId + "/cards";

        try {
            List response = restClient.get()
                    .uri(url)
                    .headers(h -> h.addAll(buildHeaders(accessToken)))
                    .retrieve()
                    .body(List.class);
            return response != null ? response : Collections.emptyList();
        } catch (Exception e) {
            return Collections.emptyList();
        }
    }

    /**
     * Salva um card_token (gerado no frontend via MercadoPago.js SDK)
     * como cartão do Customer para cobranças futuras.
     */
    public Map<String, Object> saveCard(String customerId, String cardToken) {
        String accessToken = getAccessToken();
        if (accessToken == null) {
            log.error("[MpCustomer] Access token não disponível. Não é possível salvar cartão.");
            return Map.of("error", "CONFIG_MISSING", "message", "Configuração de pagamento incompleta.");
        }
        String url = getBaseUrl() + "/v1/customers/" + customerId + "/cards";

        Map<String, String> body = Map.of("token", cardToken);

        return restClient.post()
                .uri(url)
                .headers(h -> h.addAll(buildHeaders(accessToken)))
                .body(body)
                .retrieve()
                .body(Map.class);
    }

    /**
     * Busca o usuário pelo e-mail e salva o cartão tokenizado,
     * garantindo que a API não precise lidar com UserEntity/UserRepository.
     */
    public void saveCardByEmail(String email, String cardToken) {
        userRepository.findByEmail(email).ifPresent(user -> {
            String customerId = getOrCreateCustomerId(user);
            if (customerId != null) {
                saveCard(customerId, cardToken);
            }
        });
    }

    /**
     * Remove um cartão salvo do Customer.
     */
    public void deleteCard(String customerId, String cardId) {
        String accessToken = getAccessToken();
        if (accessToken == null)
            return;
        String url = getBaseUrl() + "/v1/customers/" + customerId + "/cards/" + cardId;
        restClient.delete()
                .uri(url)
                .headers(h -> h.addAll(buildHeaders(accessToken)))
                .retrieve()
                .toBodilessEntity();
    }

    private HttpHeaders buildHeaders(String accessToken) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.setBearerAuth(accessToken);
        return headers;
    }

    /**
     * Busca o access token da configuração dinâmica (banco de dados).
     */
    private String getAccessToken() {
        try {
            Optional<String> configJson = configGateway.findConfigJson("MERCADO_PAGO", "PRODUCTION");
            if (configJson.isPresent()) {
                JsonNode root = objectMapper.readTree(configJson.get());
                
                String mode = root.path("mode").asText("production");
                JsonNode credentialsBase = "sandbox".equalsIgnoreCase(mode) ? root.path("test_credentials") : root.path("production_credentials");
                
                // Fallback para legado se as novas subpastas de dual keys não existirem
                if (credentialsBase.isMissingNode() && !root.path("credentials").isMissingNode()) {
                    credentialsBase = root.path("credentials");
                }

                String token = credentialsBase.path("accessToken").asText(null);
                if (token != null && !token.isBlank()) {
                    return token;
                }
            }
        } catch (Exception e) {
            log.warn("[MpCustomer] Erro ao ler access token da config dinâmica: {}", e.getMessage());
        }

        return null;
    }

    private String getBaseUrl() {
        String url = env.getProperty("MP_API_URL", "https://api.mercadopago.com");
        return url.endsWith("/") ? url.substring(0, url.length() - 1) : url;
    }
}

