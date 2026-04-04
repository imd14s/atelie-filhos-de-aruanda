package com.atelie.ecommerce.api.webhook;
 
import com.atelie.ecommerce.application.service.order.OrderService;
import com.atelie.ecommerce.application.service.payment.PaymentService;
import com.atelie.ecommerce.domain.exception.BusinessException;
import com.atelie.ecommerce.domain.exception.ForbiddenException;
import com.atelie.ecommerce.domain.service.port.ServiceProviderConfigGateway;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
 
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.InvalidKeyException;
import java.security.NoSuchAlgorithmException;
import java.util.UUID;
 
/**
 * Controller for handling external service webhooks (e.g., Mercado Pago).
 * Follows Clean Architecture by delegating domain logic and persistence to services.
 */
@Slf4j
@RestController
@RequestMapping("/api/webhooks")
public class WebhookController {
 
    private final OrderService orderService;
    private final PaymentService paymentService;
    private final ServiceProviderConfigGateway configGateway;
    private final ObjectMapper objectMapper;
 
    public WebhookController(OrderService orderService,
                             PaymentService paymentService,
                             ServiceProviderConfigGateway configGateway,
                             ObjectMapper objectMapper) {
        this.orderService = orderService;
        this.paymentService = paymentService;
        this.configGateway = configGateway;
        this.objectMapper = objectMapper;
    }
 
    /**
     * Receives and processes Mercado Pago payment notifications.
     */
    @PostMapping("/mercadopago")
    public ResponseEntity<Void> handleMercadoPago(
            @RequestBody String rawPayload,
            @RequestHeader(value = "x-signature", required = false) String signatureHeader,
            @RequestHeader(value = "x-request-id", required = false) String requestId) {
        
        boolean isLiveMode = extractLiveMode(rawPayload);
        String dataId = extractDataId(rawPayload);
 
        // Validar assinatura (Security First)
        if (!validateSignature(dataId, requestId, signatureHeader, isLiveMode)) {
            log.error("Invalid signature for Mercado Pago webhook. dataId: {}, requestId: {}", dataId, requestId);
            throw new ForbiddenException("Invalid webhook signature");
        }
 
        if (dataId == null) {
            log.warn("Mercado Pago Webhook: dataId not found in payload.");
            return ResponseEntity.ok().build();
        }
 
        // Delegar busca e validação para o service de domínio
        com.atelie.ecommerce.domain.payment.model.TransactionResult payment = 
            paymentService.findByExternalId(dataId, isLiveMode);
 
        if (payment == null || payment.isError()) {
            log.error("Error fetching payment {} from Mercado Pago.", dataId);
            // Retornamos 200 porque o erro é no processamento/integração, não na rota
            return ResponseEntity.ok().build();
        }
 
        String orderIdStr = payment.getExternalReference();
        if (orderIdStr == null || orderIdStr.isBlank()) {
            log.warn("Mercado Pago Webhook: External reference (orderId) missing for payment {}.", dataId);
            return ResponseEntity.ok().build();
        }
 
        try {
            UUID orderId = UUID.fromString(orderIdStr);
            orderService.processPaymentNotification(
                orderId, 
                payment.getAmount(), 
                payment.getStatus(), 
                dataId
            );
        } catch (IllegalArgumentException e) {
            throw new BusinessException("Invalid order ID format in external reference: " + orderIdStr);
        }
        
        return ResponseEntity.ok().build();
    }
 
    private boolean validateSignature(String dataId, String requestId, String signatureHeader, boolean isLiveMode) {
        if (signatureHeader == null || requestId == null || dataId == null) return false;
 
        try {
            // 1. Obter Secret da Configuração
            String mode = isLiveMode ? "PRODUCTION" : "SANDBOX";
            String configJson = configGateway.findConfigJson("MERCADO_PAGO", mode)
                    .orElseThrow(() -> new BusinessException("Mercado Pago configuration not found for mode: " + mode));
 
            JsonNode config = objectMapper.readTree(configJson);
            String secret = isLiveMode ? 
                config.path("production_credentials").path("webhookSecret").asText() :
                config.path("sandbox_credentials").path("webhookSecret").asText();
 
            if (secret == null || secret.isBlank()) {
                throw new BusinessException("Webhook secret missing in configuration");
            }
 
            // 2. Parse Signature Header (ts=123,v1=hex)
            String[] parts = signatureHeader.split(",");
            String ts = null;
            String v1 = null;
            for (String part : parts) {
                if (part.startsWith("ts=")) ts = part.substring(3);
                else if (part.startsWith("v1=")) v1 = part.substring(3);
            }
 
            if (ts == null || v1 == null) return false;
 
            // 3. Gerar manifest e HMAC
            String manifest = "id:" + dataId + ";request-id:" + requestId + ";ts:" + ts + ";";
            Mac sha256HMAC = Mac.getInstance("HmacSHA256");
            sha256HMAC.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            byte[] hashBytes = sha256HMAC.doFinal(manifest.getBytes(StandardCharsets.UTF_8));
            
            StringBuilder hexString = new StringBuilder();
            for (byte b : hashBytes) {
                String hex = Integer.toHexString(0xff & b);
                if (hex.length() == 1) hexString.append('0');
                hexString.append(hex);
            }
 
            return hexString.toString().equalsIgnoreCase(v1);
 
        } catch (JsonProcessingException e) {
            throw new BusinessException("Error parsing Mercado Pago configuration JSON", e);
        } catch (NoSuchAlgorithmException | InvalidKeyException e) {
            throw new BusinessException("Security algorithm error during signature validation", e);
        }
    }
 
    private String extractDataId(String rawPayload) {
        try {
            JsonNode root = objectMapper.readTree(rawPayload);
            JsonNode dataNode = root.path("data").path("id");
            if (!dataNode.isMissingNode() && !dataNode.isNull()) return dataNode.asText();
            JsonNode idNode = root.path("id");
            if (!idNode.isMissingNode() && !idNode.isNull()) return idNode.asText();
        } catch (JsonProcessingException e) {
            throw new BusinessException("Malformed JSON payload in webhook", e);
        }
        return null;
    }
 
    private boolean extractLiveMode(String rawPayload) {
        try {
            JsonNode root = objectMapper.readTree(rawPayload);
            return root.path("live_mode").asBoolean(true);
        } catch (JsonProcessingException e) {
            throw new BusinessException("Malformed JSON payload in webhook (live_mode check)", e);
        }
    }
}
