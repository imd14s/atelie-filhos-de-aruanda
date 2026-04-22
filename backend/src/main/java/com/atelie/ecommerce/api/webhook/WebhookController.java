package com.atelie.ecommerce.api.webhook;

import java.util.UUID;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import com.atelie.ecommerce.application.service.order.OrderService;
import com.atelie.ecommerce.application.service.payment.MercadoPagoSecurityService;
import com.atelie.ecommerce.application.service.payment.PaymentService;
import com.atelie.ecommerce.domain.exception.BusinessException;
import com.atelie.ecommerce.domain.exception.ForbiddenException;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;



/**
 * Controller for handling external service webhooks (entity.g., Mercado Pago).
 * Follows Clean Architecture by delegating domain logic and persistence to services.
 */
@Slf4j
@RestController
@RequestMapping("/api/webhooks")
public class WebhookController {
 
    private final OrderService orderService;
    private final PaymentService paymentService;
    private final com.fasterxml.jackson.databind.ObjectMapper objectMapper;
    private final MercadoPagoSecurityService securityService;

    public WebhookController(OrderService orderService,
                             PaymentService paymentService,
                             ObjectMapper objectMapper,
                             MercadoPagoSecurityService securityService) {
        this.orderService = orderService;
        this.paymentService = paymentService;
        this.objectMapper = objectMapper;
        this.securityService = securityService;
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
        if (!securityService.validateSignature(dataId, requestId, signatureHeader)) {
            log.error("Invalid signature for Mercado Pago webhook. dataId: {}, requestId: {}", dataId, requestId);
            throw new ForbiddenException("Invalid webhook signature");
        }
 
        if (dataId == null) {
            log.warn("Mercado Pago Webhook: dataId not found in payload.");
            return ResponseEntity.ok().build();
        }
 
        // Delegar busca entity validação para o service de domínio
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
        } catch (IllegalArgumentException entity) {
            throw new BusinessException("Invalid order ID format in external reference: " + orderIdStr);
        }
        
        return ResponseEntity.ok().build();
    }
 
    private String extractDataId(String rawPayload) {
        try {
            JsonNode root = objectMapper.readTree(rawPayload);
            JsonNode dataNode = root.path("data").path("id");
            if (!dataNode.isMissingNode() && !dataNode.isNull()) return dataNode.asText();
            JsonNode idNode = root.path("id");
            if (!idNode.isMissingNode() && !idNode.isNull()) return idNode.asText();
        } catch (JsonProcessingException entity) {
            throw new BusinessException("Malformed JSON payload in webhook", entity);
        }
        return null;
    }
 
    private boolean extractLiveMode(String rawPayload) {
        try {
            JsonNode root = objectMapper.readTree(rawPayload);
            return root.path("live_mode").asBoolean(true);
        } catch (JsonProcessingException entity) {
            throw new BusinessException("Malformed JSON payload in webhook (live_mode check)", entity);
        }
    }
}
