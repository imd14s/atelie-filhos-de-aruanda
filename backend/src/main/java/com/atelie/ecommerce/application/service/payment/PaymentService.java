package com.atelie.ecommerce.application.service.payment;

import com.atelie.ecommerce.api.payment.dto.PaymentResponse;
import com.atelie.ecommerce.api.serviceengine.ServiceOrchestrator;
import com.atelie.ecommerce.api.serviceengine.ServiceResult;
import com.atelie.ecommerce.application.service.payment.dto.CreatePixPaymentRequest;
import com.atelie.ecommerce.domain.service.model.ServiceType;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@Service
public class PaymentService {

    private final ServiceOrchestrator orchestrator;
    private final Environment env;
    private final MercadoPagoCustomerClient customerClient;

    public PaymentService(ServiceOrchestrator orchestrator, Environment env, MercadoPagoCustomerClient customerClient) {
        this.orchestrator = orchestrator;
        this.env = env;
        this.customerClient = customerClient;
    }

    public PaymentResponse createPixPayment(UUID orderId, String customerName, String customerEmail,
            BigDecimal amount, String customerDocument) {
        return processPayment(orderId, customerName, customerEmail, amount, "pix", null, null, null, null, null, customerDocument, null, null, null, null, null, null);
    }

    public PaymentResponse processPayment(UUID orderId, String customerName, String customerEmail,
            BigDecimal amount, String paymentMethod, String paymentMethodId, String paymentToken, String cardId,
            Integer installments, String issuerId, String customerDocument, 
            java.util.List<com.atelie.ecommerce.domain.order.model.OrderItem> orderItems, String deviceId,
            String customerPhone, com.atelie.ecommerce.api.checkout.dto.CheckoutShippingRequest shipping,
            String customerId, String securityCode) {

        Map<String, Object> request = new HashMap<>();
        request.put("orderId", orderId.toString());
        request.put("customerName", customerName);
        request.put("customerEmail", customerEmail);
        request.put("customerDocument", customerDocument);
        request.put("customerPhone", customerPhone);
        request.put("amount", amount);
        request.put("device_id", deviceId);
        request.put("shipping", shipping);
        request.put("payer_id", customerId);

        // LOG DE DEBUG PARA RASTREIO DE PARAMETROS (Temporário para Produção)
        org.slf4j.LoggerFactory.getLogger(PaymentService.class).info(
            ">>>> [PAYMENT-DEBUG] Recebido: method={}, methodId={}, token={}, cardId={}, customerId={}", 
            paymentMethod, paymentMethodId, (paymentToken != null ? "PRESENTE" : "NULL"), cardId, customerId
        );

        // Mapeamento de itens para o Driver (Compliance Mercado Pago)
        if (orderItems != null && !orderItems.isEmpty()) {
            java.util.List<Map<String, Object>> items = orderItems.stream().map(item -> {
                Map<String, Object> i = new HashMap<>();
                i.put("id", item.getProductVariantId() != null ? item.getProductVariantId() : item.getProductId());
                i.put("title", item.getProductName());
                i.put("description", item.getProductName()); // COMPLIANCE
                i.put("category_id", "others"); // COMPLIANCE
                i.put("quantity", item.getQuantity());
                i.put("unit_price", item.getPrice().doubleValue());
                return i;
            }).collect(java.util.stream.Collectors.toList());
            request.put("items", items);
        }

        // Traduz o método de pagamento do frontend para o formato esperado pelo MP
        String mpPaymentMethodId = paymentMethodId;
        if (mpPaymentMethodId == null || mpPaymentMethodId.isBlank()) {
            if ("card".equalsIgnoreCase(paymentMethod)) {
                mpPaymentMethodId = "credit_card"; // Fallback apenas se o SDK não enviar a bandeira
            } else {
                mpPaymentMethodId = paymentMethod; // "pix", "boleto", etc.
            }
        }
        
        request.put("payment_method_id", mpPaymentMethodId);
        request.put("payment_method", paymentMethod);

        if (paymentToken != null) {
            request.put("token", paymentToken);
        } else if (cardId != null && customerId != null) {
            // Tokenização automática no backend para canais que não tokenizaram no frontend (ex: One-Click)
            org.slf4j.LoggerFactory.getLogger(PaymentService.class).info(">>>> [PAYMENT-DEBUG] Tokenizing cardId {} for customerId {}", cardId, customerId);
            String generatedToken = customerClient.createCardToken(customerId, cardId, securityCode);
            if (generatedToken != null) {
                request.put("token", generatedToken);
                org.slf4j.LoggerFactory.getLogger(PaymentService.class).info(">>>> [PAYMENT-DEBUG] Token generated successfully: {}", generatedToken);
            } else {
                org.slf4j.LoggerFactory.getLogger(PaymentService.class).warn(">>>> [PAYMENT-DEBUG] Failed to generate token for cardId {}", cardId);
            }
        }
        if (cardId != null)
            request.put("cardId", cardId);
        if (installments != null)
            request.put("installments", installments);
        if (issuerId != null)
            request.put("issuer_id", issuerId);

        ServiceResult result = orchestrator.execute(ServiceType.PAYMENT, request, "PRODUCTION");

        if (!result.success()) {
            throw new RuntimeException("Falha ao processar pagamento com " + result.providerCode() + ": "
                    + result.payload().get("message"));
        }

        // HIGH-4: Campo sandbox determinado pelo prefixo da chave, eliminando a verificação de variável de ambiente MP_SANDBOX
        boolean isSandbox = false;
        
        // O Driver pode nos informar através do request config se está operando no modo Sandbox.
        // Uma verificação robusta é olhar para a secret key ou public key se começa com TEST
        String activeKey = (String) result.payload().get("mp_public_key_used");
        if (activeKey != null && activeKey.startsWith("TEST-")) {
            isSandbox = true;
        }

        return new PaymentResponse(
                (String) result.payload().getOrDefault("status", "pending"),
                result.providerCode(),
                amount,
                isSandbox,
                result.payload());
    }

    public PaymentResponse createPixPayment(CreatePixPaymentRequest req) {
        return createPixPayment(req.orderId(), "Cliente", req.email(), req.amount(), null);
    }

    public ServiceResult refundPayment(String paymentExternalId, BigDecimal amount) {
        Map<String, Object> request = new HashMap<>();
        request.put("action", "REFUND");
        request.put("paymentId", paymentExternalId);
        if (amount != null) request.put("amount", amount);

        return orchestrator.execute(ServiceType.PAYMENT, request, "PRODUCTION");
    }

    public ServiceResult getInstallments(BigDecimal amount, String bin, String paymentMethodId) {
        Map<String, Object> request = new HashMap<>();
        request.put("action", "GET_INSTALLMENTS");
        request.put("amount", amount);
        if (bin != null) request.put("bin", bin);
        if (paymentMethodId != null) request.put("payment_method_id", paymentMethodId);

        return orchestrator.execute(ServiceType.PAYMENT, request, "PRODUCTION");
    }

    public ServiceResult searchPaymentByReference(String externalReference) {
        Map<String, Object> request = new HashMap<>();
        request.put("action", "SEARCH");
        request.put("external_reference", externalReference);

        return orchestrator.execute(ServiceType.PAYMENT, request, "PRODUCTION");
    }
}
