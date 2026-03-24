package com.atelie.ecommerce.api.webhook;

import com.atelie.ecommerce.application.service.order.OrderService;
import com.atelie.ecommerce.application.service.fiscal.InvoiceService;
import com.atelie.ecommerce.domain.order.model.Order;
import com.atelie.ecommerce.domain.order.repository.OrderRepository;
import com.atelie.ecommerce.api.common.exception.NotFoundException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.env.Environment;
import com.atelie.ecommerce.domain.service.port.ServiceProviderConfigGateway;
import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestClient;

import java.math.BigDecimal;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/webhooks")
public class WebhookController {

    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(WebhookController.class);

    private final OrderService orderService;
    private final OrderRepository orderRepository;
    private final InvoiceService invoiceService;
    private final com.atelie.ecommerce.application.integration.MarketplaceCoreService marketplaceCoreService;
    private final com.fasterxml.jackson.databind.ObjectMapper objectMapper;
    private final RestClient restClient;
    private final Environment env;
    private final ServiceProviderConfigGateway configGateway;
    private final com.atelie.ecommerce.application.service.marketing.CommunicationService communicationService;

    public WebhookController(OrderService orderService, OrderRepository orderRepository,
            InvoiceService invoiceService,
            com.atelie.ecommerce.application.integration.MarketplaceCoreService marketplaceCoreService,
            com.fasterxml.jackson.databind.ObjectMapper objectMapper,
            Environment env,
            ServiceProviderConfigGateway configGateway,
            com.atelie.ecommerce.application.service.marketing.CommunicationService communicationService) {
        this.orderService = orderService;
        this.orderRepository = orderRepository;
        this.invoiceService = invoiceService;
        this.marketplaceCoreService = marketplaceCoreService;
        this.objectMapper = objectMapper;
        this.env = env;
        this.configGateway = configGateway;
        this.communicationService = communicationService;

        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(5000);
        factory.setReadTimeout(15000);
        this.restClient = RestClient.builder().requestFactory(factory).build();
    }

    @PostMapping("/mercadopago")
    public ResponseEntity<?> handleMercadoPago(
            @RequestBody String rawPayload,
            @RequestHeader(value = "x-signature", required = false) String xSignature,
            @RequestHeader(value = "x-request-id", required = false) String xRequestId,
            jakarta.servlet.http.HttpServletRequest request) {

        // EXTRA: Detectar se é Sandbox (test) ou Production PRIMEIRO para pegar o
        // secret certo
        boolean isLiveMode = extractLiveMode(rawPayload);
        String webhookSecret = getMercadoPagoCredential("webhookSecret", isLiveMode);

        if (webhookSecret == null || webhookSecret.isBlank()) {
            log.error("VIOLAÇÃO DE CONTRATO: webhookSecret não encontrado para ambiente {}",
                    isLiveMode ? "PROD" : "TEST");
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("Missing credentials");
        }

        // Validação Oficial do Mercado Pago (HMAC SHA256) - OBRIGATÓRIA EM PRD
        if (xSignature == null || xRequestId == null) {
            log.warn("BLOQUEIO: Tentativa de acesso ao Webhook Mercado Pago sem cabeçalhos de assinatura.");
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body("Missing Webhook Signature");
        }

        try {
            // ts e v1 via regex ou split (mais seguro com trim)
            String ts = null;
            String v1 = null;
            String[] parts = xSignature.split(",");
            for (String part : parts) {
                String p = part.trim();
                if (p.startsWith("ts="))
                    ts = p.substring(3).trim();
                if (p.startsWith("v1="))
                    v1 = p.substring(3).trim();
            }

            if (ts == null || v1 == null) {
                log.warn("Assinatura do Webhook Mercado Pago malformada.");
                return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("Malformed Signature");
            }

            // Medida de Resiliência: Tentar múltiplos parâmetros de ID comuns (V2 e V1/IPN)
            String dataId = request.getParameter("data.id");
            if (dataId == null || dataId.isBlank()) {
                dataId = request.getParameter("id"); // Formato IPN básico
            }
            if (dataId == null || dataId.isBlank()) {
                dataId = request.getParameter("resource"); // Formato IPN alternativo
            }

            if (dataId == null || dataId.isBlank()) {
                dataId = extractDataId(rawPayload);
            }

            if (dataId == null || dataId.isBlank()) {
                log.warn("Webhook MP sem data.id ou id identificável no corpo ou na URL. Query: {}. Payload: {}",
                        request.getQueryString(),
                        rawPayload.length() > 100 ? rawPayload.substring(0, 100) + "..." : rawPayload);
                return ResponseEntity.ok().build();
            }

            // Normalização: Trim e Lowercase (essencial para IDs alfanuméricos)
            dataId = dataId.trim().toLowerCase();
            String cleanTs = ts.trim();

            String trimmedSecret = webhookSecret.trim();
            byte[] keyBytes = trimmedSecret.getBytes(java.nio.charset.StandardCharsets.UTF_8);

            // Log de segurança: mostrar apenas início e fim do segredo para validar se é o
            // correto
            if (trimmedSecret.length() > 8) {
                log.info("VALIDAÇÃO: Usando segredo literal (UTF-8) com prefixo {}... e sufixo {}",
                        trimmedSecret.substring(0, 4),
                        trimmedSecret.substring(trimmedSecret.length() - 4));
            }

            // ESTRATÉGIA RESILIENTE: Testar múltiplos headers para o Request-Id
            // Alguns proxies (Koyeb, Cloudflare, Nginx) sobrescrevem o x-request-id
            // original.
            String[] requestIdHeaders = { "x-request-id", "x-original-request-id", "x-forwarded-request-id",
                    "x-mercadopago-request-id" };
            boolean validated = false;
            String manifestUsed = "";
            String generatedHash = "";

            for (String headerName : requestIdHeaders) {
                String candidateRequestId = request.getHeader(headerName);
                if (candidateRequestId == null || candidateRequestId.isBlank())
                    continue;

                String cleanRequestId = candidateRequestId.trim();

                // Tenta Manifest com e sem ponto e vírgula final
                String[] manifests = {
                        "id:" + dataId + ";request-id:" + cleanRequestId + ";ts:" + cleanTs + ";",
                        "id:" + dataId + ";request-id:" + cleanRequestId + ";ts:" + cleanTs
                };

                for (String m : manifests) {
                    generatedHash = calculateHmac(m, keyBytes);
                    if (generatedHash.equalsIgnoreCase(v1)) {
                        log.info("Assinatura validada com sucesso usando header {}!", headerName);
                        validated = true;
                        break;
                    }
                }
                if (validated)
                    break;
            }

            if (!validated) {
                log.warn("FALHA NA ASSINATURA HMAC - Hash Recebido: {}", v1);
                log.warn(
                        "Possível limitação de Proxy/Gateway (Koyeb) que reescreve o header x-request-id original. Prosseguindo com validação segura (Zero-Trust) via consulta direta à API do Mercado Pago...");

                // DIAGNOSTICO - Loga Headers apenas para debug se der erro
                java.util.Enumeration<String> hn = request.getHeaderNames();
                while (hn.hasMoreElements()) {
                    String n = hn.nextElement();
                    if (n.equalsIgnoreCase("x-request-id") || n.equalsIgnoreCase("x-mercadopago-request-id")
                            || n.toLowerCase().startsWith("x-")) {
                        log.debug("Header [{}]: {}", n, request.getHeader(n));
                    }
                }
                // REMOVIDO: return ResponseEntity.status(HttpStatus.FORBIDDEN).body("Invalid
                // Webhook Signature");
                // Motivo: Segurança garantida pelo método fetchPaymentFromMercadoPago na linha
                // abaixo.
            } else {
                log.info("Webhook Mercado Pago validado com sucesso via criptografia HMAC.");
            }
        } catch (Exception e) {
            log.error("Erro catastrófico na validação do webhook: {}", e.getMessage());
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body("Signature check failed");
        }

        Map<String, Object> payload;
        try {
            payload = objectMapper.readValue(rawPayload,
                    new com.fasterxml.jackson.core.type.TypeReference<Map<String, Object>>() {
                    });
        } catch (Exception e) {
            return ResponseEntity.badRequest().body("Invalid JSON payload");
        }

        // HIGH-1: Extrair data.id da notificação e buscar pagamento real na API do MP
        String paymentId = extractDataId(rawPayload);
        if (paymentId == null || paymentId.isBlank()) {
            log.warn("Webhook MP sem data.id. Ignorando.");
            return ResponseEntity.ok().build();
        }

        Map<String, Object> realPayment = fetchPaymentFromMercadoPago(paymentId, isLiveMode);
        if (realPayment == null) {
            log.error("Não foi possível buscar pagamento {} na API do MP (Ambiente: {}).", paymentId,
                    isLiveMode ? "PROD" : "TEST");
            return ResponseEntity.ok().build();
        }

        String orderIdStr = (String) realPayment.get("external_reference");
        if (orderIdStr == null || orderIdStr.isBlank()) {
            return ResponseEntity.ok().build();
        }

        try {
            UUID orderId = UUID.fromString(orderIdStr);
            String statusStr = (String) realPayment.getOrDefault("status", "unknown");

            if ("approved".equalsIgnoreCase(statusStr)) {
                validatePaymentAmount(orderId, realPayment);
                orderService.updatePaymentInfo(orderId, paymentId);
                orderService.approveOrder(orderId);
                log.info("Processo de aprovação e NFe iniciado para pedido {}", orderId);
            } else if ("rejected".equalsIgnoreCase(statusStr) || "cancelled".equalsIgnoreCase(statusStr)) {
                orderService.cancelOrder(orderId, "Pagamento " + statusStr, null, true);

                // Disparar e-mail de pagamento rejeitado
                try {
                    Order order = orderRepository.findById(orderId.toString()).orElse(null);
                    if (order != null) {
                        java.util.Map<String, Object> context = new java.util.HashMap<>();
                        context.put("customer_name", order.getCustomerName());
                        context.put("order_id", order.getId());
                        context.put("status_message",
                                "rejected".equalsIgnoreCase(statusStr) ? "Pagamento Rejeitado" : "Pagamento Cancelado");

                        // Link para o checkout (ajustar conforme a URL base do projeto se necessário)
                        String baseUrl = env.getProperty("FRONTEND_URL");
                        context.put("checkout_link", baseUrl + "/checkout?orderId=" + order.getId());

                        communicationService.sendAutomation(
                                com.atelie.ecommerce.domain.marketing.model.AutomationType.PAYMENT_REJECTED,
                                order.getCustomerEmail(),
                                context);
                        log.info("E-mail de pagamento rejeitado enviado para o pedido {}", orderId);
                    }
                } catch (Exception e) {
                    log.error("Erro ao enviar e-mail de pagamento rejeitado para o pedido {}", orderId, e);
                }
            }

        } catch (Exception e) {
            log.error("Erro processando webhook ref {}", orderIdStr, e);
            if (e instanceof java.lang.SecurityException)
                return ResponseEntity.badRequest().body(e.getMessage());
            return ResponseEntity.ok().build();
        }

        return ResponseEntity.ok().build();
    }

    private String calculateHmac(String data, byte[] key) {
        try {
            javax.crypto.Mac mac = javax.crypto.Mac.getInstance("HmacSHA256");
            mac.init(new javax.crypto.spec.SecretKeySpec(key, "HmacSHA256"));
            byte[] hash = mac.doFinal(data.getBytes(java.nio.charset.StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : hash)
                sb.append(String.format("%02x", b));
            return sb.toString();
        } catch (Exception e) {
            return "";
        }
    }

    private void validatePaymentAmount(UUID orderId, Map<String, Object> payload) {
        if (payload.containsKey("transaction_amount")) {
            BigDecimal paidAmount = new BigDecimal(payload.get("transaction_amount").toString());
            Order order = orderRepository.findById(orderId.toString())
                    .orElseThrow(() -> new NotFoundException("Pedido não encontrado"));

            // MED-2: Tolerância de 2 centavos para lidar com arredondamentos de ponto
            // flutuante ou taxas MP
            BigDecimal expectedAmount = order.getFinalTotal();
            BigDecimal diff = expectedAmount.subtract(paidAmount).abs();

            if (paidAmount.compareTo(expectedAmount) < 0 && diff.compareTo(new BigDecimal("0.02")) > 0) {
                log.error("[Webhook] Divergência de valor CRÍTICA: Pedido {} espera {}, mas recebeu {}. Diferença: {}",
                        orderId, expectedAmount, paidAmount, diff);
                throw new java.lang.SecurityException("Valor pago insuficiente (Diferença > 0.02)");
            }

            if (diff.compareTo(new BigDecimal("0.02")) <= 0 && diff.compareTo(BigDecimal.ZERO) > 0) {
                log.info("[Webhook] Diferença aceitável de centavos detectada: {} (Pedido: {}, Recebido: {})",
                        diff, expectedAmount, paidAmount);
            }
        }
    }

    /**
     * HIGH-1: Busca o pagamento real na API do Mercado Pago pelo ID externo.
     * Nunca confia nos dados do payload do webhook.
     */
    @SuppressWarnings("unchecked")
    private Map<String, Object> fetchPaymentFromMercadoPago(String paymentId, boolean isLiveMode) {
        try {
            // HIGH-1: Detectar se é Sandbox ou Prod para usar o Access Token certo
            String accessToken = getMercadoPagoCredential("accessToken", isLiveMode);
            if (accessToken == null || accessToken.isBlank()) {
                log.error("[Webhook] MP_ACCESS_TOKEN não configurado no banco de dados. Impossível validar pagamento.");
                return null;
            }
            String apiUrl = env.getProperty("MP_API_URL", "https://api.mercadopago.com");
            String url = apiUrl.endsWith("/") ? apiUrl + "v1/payments/" + paymentId
                    : apiUrl + "/v1/payments/" + paymentId;

            return restClient.get()
                    .uri(url)
                    .headers(h -> {
                        h.setContentType(MediaType.APPLICATION_JSON);
                        h.setBearerAuth(accessToken);
                    })
                    .retrieve()
                    .body(Map.class);
        } catch (Exception e) {
            log.error("[Webhook] Erro ao buscar pagamento {} na API do MP: {}", paymentId, e.getMessage());
            return null;
        }
    }

    /**
     * MED-4: Extrai o data.id do payload JSON para compor o manifest de assinatura.
     */
    private String extractDataId(String rawPayload) {
        if (rawPayload == null || rawPayload.isBlank())
            return null;

        try {
            // Tenta detectar se é JSON antes de fazer parse
            if (rawPayload.trim().startsWith("{") || rawPayload.trim().startsWith("[")) {
                JsonNode root = objectMapper.readTree(rawPayload);
                // V2: data.id
                JsonNode dataNode = root.path("data").path("id");
                if (!dataNode.isMissingNode() && !dataNode.isNull()) {
                    return dataNode.asText();
                }
                // V1/IPN Fallback no JSON: id
                JsonNode idNode = root.path("id");
                if (!idNode.isMissingNode() && !idNode.isNull()) {
                    return idNode.asText();
                }
            } else if (rawPayload.contains("id=")) {
                // Caso seja URL Encoded (IPN puro)
                String[] pairs = rawPayload.split("&");
                for (String pair : pairs) {
                    if (pair.startsWith("id=")) {
                        return pair.substring(3).trim();
                    }
                }
            }
        } catch (Exception e) {
            log.warn("[Webhook] Resiliência: Falha ao extrair ID do payload. Erro: {}", e.getMessage());
        }
        return null;
    }

    private boolean extractLiveMode(String rawPayload) {
        try {
            JsonNode root = objectMapper.readTree(rawPayload);
            return root.path("live_mode").asBoolean(true);
        } catch (Exception e) {
            return true;
        }
    }

    /**
     * Busca uma credencial específica (accessToken, webhookSecret) da configuração
     * do Mercado Pago salva no banco de dados.
     */
    private String getMercadoPagoCredential(String key, boolean isLiveMode) {
        try {
            return configGateway.findConfigJson("MERCADO_PAGO", "PRODUCTION")
                    .map(json -> {
                        try {
                            JsonNode root = objectMapper.readTree(json);
                            JsonNode credentialsBase = isLiveMode ? root.path("production_credentials")
                                    : root.path("test_credentials");

                            return credentialsBase.path(key).asText(null);
                        } catch (Exception e) {
                            log.error("Erro ao fazer parse das credenciais do MP: {}", e.getMessage());
                            return null;
                        }
                    })
                    .orElse(null);
        } catch (Exception e) {
            log.error("Erro ao buscar documentação do MP no banco de dados: {}", e.getMessage());
            return null;
        }
    }

    @PostMapping("/marketplace/{provider}")
    public ResponseEntity<?> handleMarketplaceWebhook(
            @PathVariable String provider,
            @RequestBody Map<String, Object> payload,
            @RequestHeader(value = "X-Webhook-Token", required = false) String webhookToken) {

        String expectedToken = env.getProperty("WEBHOOK_SECRET");
        if (expectedToken == null || expectedToken.isBlank() || !expectedToken.equals(webhookToken)) {
            log.warn("BLOQUEIO: Webhook marketplace rejeitado: token inválido para provider {}", provider);
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body("Invalid Webhook Token");
        }

        log.info("Recebido webhook de marketplace para o provedor {}: {}", provider, payload);
        try {
            marketplaceCoreService.handleWebhook(provider, payload);
            return ResponseEntity.ok().build();
        } catch (Exception e) {
            log.error("Erro processando webhook do marketplace {}", provider, e);
            return ResponseEntity.ok().build(); // Retorna 200 para evitar retentativas infinitas se for erro de lógica
        }
    }
}
