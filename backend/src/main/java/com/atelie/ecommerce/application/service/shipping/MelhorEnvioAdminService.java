package com.atelie.ecommerce.application.service.shipping;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import com.atelie.ecommerce.infrastructure.shipping.melhorenvio.MelhorEnvioClient;

@Service
public class MelhorEnvioAdminService {

    private static final Logger log = LoggerFactory.getLogger(MelhorEnvioAdminService.class);
    private static final String PROVIDER_NAME = "Melhor Envio";
    private static final long BALANCE_CACHE_TTL_SECONDS = 30L;

    private final MelhorEnvioClient client;
    private final MelhorEnvioAuthService authService;

    private Map<String, Object> cachedBalance;
    private Instant cacheExpiry;

    public MelhorEnvioAdminService(MelhorEnvioClient client, MelhorEnvioAuthService authService) {
        this.client = client;
        this.authService = authService;
    }

    private Map<String, Object> fetchBalance() {
        if (cachedBalance != null && Instant.now().isBefore(cacheExpiry)) {
            return cachedBalance;
        }
        try {
            String token = authService.getValidToken(PROVIDER_NAME);
            String baseUrl = authService.getBaseUrl(PROVIDER_NAME);
            cachedBalance = client.getBalance(baseUrl, token);
            cacheExpiry = Instant.now().plusSeconds(BALANCE_CACHE_TTL_SECONDS);
            return cachedBalance;
        } catch (Exception exception) {
            if (cachedBalance != null) {
                log.warn("Erro ao atualizar saldo Melhor Envio, usando cache: {}", exception.getMessage());
                return cachedBalance;
            }
            log.error("Erro ao consultar saldo Melhor Envio: {}", exception.getMessage());
            throw new RuntimeException("Falha ao consultar saldo Melhor Envio", exception);
        }
    }

    public BigDecimal getBalance() {
        Map<String, Object> response = fetchBalance();
        return new BigDecimal(response.getOrDefault("balance", "0").toString());
    }

    public String getBalanceCurrency() {
        Map<String, Object> response = fetchBalance();
        return (String) response.getOrDefault("currency", "BRL");
    }

    public Map<String, Object> getLabelInfo(String orderId) {
        try {
            String token = authService.getValidToken(PROVIDER_NAME);
            String baseUrl = authService.getBaseUrl(PROVIDER_NAME);
            return client.getOrderInfo(baseUrl, token, orderId);
        } catch (Exception exception) {
            log.error("Erro ao consultar info da etiqueta {}: {}", orderId, exception.getMessage());
            throw new RuntimeException("Falha ao consultar informações da etiqueta", exception);
        }
    }

    public String printLabel(String orderId, String format) {
        try {
            String token = authService.getValidToken(PROVIDER_NAME);
            String baseUrl = authService.getBaseUrl(PROVIDER_NAME);
            return client.printFile(baseUrl, token, format, orderId);
        } catch (Exception exception) {
            log.error("Erro ao imprimir etiqueta {}: {}", orderId, exception.getMessage());
            throw new RuntimeException("Falha ao gerar arquivo de impressão", exception);
        }
    }

    public String previewLabel(String orderId) {
        try {
            String token = authService.getValidToken(PROVIDER_NAME);
            String baseUrl = authService.getBaseUrl(PROVIDER_NAME);
            Map<String, Object> payload = Map.of("orders", List.of(orderId));
            Map<String, Object> response = client.preview(baseUrl, token, payload);
            return (String) response.get("url");
        } catch (Exception exception) {
            log.error("Erro ao gerar preview da etiqueta {}: {}", orderId, exception.getMessage());
            throw new RuntimeException("Falha ao gerar pré-visualização da etiqueta", exception);
        }
    }

    // Reason IDs for label cancellation per Melhor Envio API docs
    private static final Map<String, Integer> CANCEL_REASONS = Map.of(
            "arrependimento", 1,
            "erro_endereco", 2,
            "desistencia", 3,
            "produto_indisponivel", 4,
            "outro", 5
    );

    /**
     * Maps a free-text description to the nearest Melhor Envio reason_id.
     * Defaults to reason_id=2 (erro no endereço / desistência) when no keyword matches.
     */
    private int resolveCancelReasonId(String description) {
        if (description == null) return 2;
        String lower = description.toLowerCase();
        if (lower.contains("arrepend") || lower.contains("desist")) return 1;
        if (lower.contains("endere") || lower.contains("cep")) return 2;
        if (lower.contains("produto") || lower.contains("estoque")) return 4;
        if (lower.contains("outro") || lower.contains("outros")) return 5;
        return 3; // default: desistência
    }

    public Map<String, Object> cancelLabel(String orderId, String description) {
        try {
            String token = authService.getValidToken(PROVIDER_NAME);
            String baseUrl = authService.getBaseUrl(PROVIDER_NAME);
            int reasonId = resolveCancelReasonId(description);
            Map<String, Object> payload = Map.of("order", Map.of("id", orderId, "reason_id", reasonId, "description", description));
            return client.cancel(baseUrl, token, payload);
        } catch (Exception exception) {
            log.error("Erro ao cancelar etiqueta {}: {}", orderId, exception.getMessage());
            throw new RuntimeException("Falha ao cancelar etiqueta", exception);
        }
    }

    public boolean checkCancellable(String orderId) {
        try {
            String token = authService.getValidToken(PROVIDER_NAME);
            String baseUrl = authService.getBaseUrl(PROVIDER_NAME);
            Map<String, Object> payload = Map.of("orders", List.of(orderId));
            Map<String, Object> response = client.cancellable(baseUrl, token, payload);
            return Boolean.TRUE.equals(response.get("cancellable"));
        } catch (Exception exception) {
            log.error("Erro ao verificar cancelamento da etiqueta {}: {}", orderId, exception.getMessage());
            return false;
        }
    }

    public String printDace(String orderId, String format) {
        try {
            String token = authService.getValidToken(PROVIDER_NAME);
            String baseUrl = authService.getBaseUrl(PROVIDER_NAME);
            return client.printDace(baseUrl, token, format, orderId);
        } catch (Exception exception) {
            log.error("Erro ao imprimir DACE {}: {}", orderId, exception.getMessage());
            throw new RuntimeException("Falha ao gerar DACE", exception);
        }
    }

    public Map<String, Object> getTracking(String orderId) {
        try {
            String token = authService.getValidToken(PROVIDER_NAME);
            String baseUrl = authService.getBaseUrl(PROVIDER_NAME);
            Map<String, Object> payload = Map.of("orders", List.of(orderId));
            return client.getTracking(baseUrl, token, payload);
        } catch (Exception exception) {
            log.error("Erro ao consultar tracking {}: {}", orderId, exception.getMessage());
            throw new RuntimeException("Falha ao consultar tracking", exception);
        }
    }

    /**
     * GET /api/v2/me/shipment/companies — Lista transportadoras disponíveis.
     */
    public List<Map<String, Object>> getCompanies() {
        try {
            String token = authService.getValidToken(PROVIDER_NAME);
            String baseUrl = authService.getBaseUrl(PROVIDER_NAME);
            return client.getCompanies(baseUrl, token);
        } catch (Exception exception) {
            log.error("Erro ao listar transportadoras: {}", exception.getMessage());
            throw new RuntimeException("Falha ao listar transportadoras", exception);
        }
    }

    public Map<String, Object> searchOrder(String query) {
        try {
            String token = authService.getValidToken(PROVIDER_NAME);
            String baseUrl = authService.getBaseUrl(PROVIDER_NAME);
            return client.search(baseUrl, token, query);
        } catch (Exception exception) {
            log.error("Erro ao buscar etiquetas: {}", exception.getMessage());
            throw new RuntimeException("Falha ao buscar etiquetas", exception);
        }
    }

    /**
     * Busca dados do remetente (usuário + endereços) da API do Melhor Envio.
     * Retorna um mapa com "user" (dados de cadastro) e "addresses" (lista de endereços).
     */
    public Map<String, Object> getSellerInfo() {
        try {
            String token = authService.getValidToken(PROVIDER_NAME);
            String baseUrl = authService.getBaseUrl(PROVIDER_NAME);

            Map<String, Object> userInfo = client.getUserInfo(baseUrl, token);
            List<Map<String, Object>> addresses = client.getUserAddresses(baseUrl, token);

            Map<String, Object> result = new java.util.HashMap<>();
            result.put("user", userInfo);
            result.put("addresses", addresses);
            return result;
        } catch (Exception exception) {
            log.error("Erro ao buscar dados do remetente no Melhor Envio: {}", exception.getMessage());
            throw new RuntimeException("Falha ao buscar dados do remetente", exception);
        }
    }
}
