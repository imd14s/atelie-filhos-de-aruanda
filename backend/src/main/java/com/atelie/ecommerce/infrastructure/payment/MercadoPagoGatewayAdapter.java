package com.atelie.ecommerce.infrastructure.payment;

import com.atelie.ecommerce.infrastructure.serviceengine.ServiceOrchestrator;
import com.atelie.ecommerce.infrastructure.serviceengine.ServiceResult;
import com.atelie.ecommerce.application.service.payment.MercadoPagoCustomerClient;
import com.atelie.ecommerce.domain.payment.model.PaymentRequest;
import com.atelie.ecommerce.domain.payment.model.SavedCard;
import com.atelie.ecommerce.domain.payment.model.TransactionResult;
import com.atelie.ecommerce.domain.payment.model.TransactionSearchResult;
import com.atelie.ecommerce.domain.payment.port.PaymentGatewayPort;
import com.atelie.ecommerce.domain.service.model.ServiceType;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Adaptador de infraestrutura para o Mercado Pago que implementa a interface de domínio.
 */
@Component
@RequiredArgsConstructor
public class MercadoPagoGatewayAdapter implements PaymentGatewayPort {

    private final MercadoPagoCustomerClient client;
    private final ServiceOrchestrator orchestrator;

    @Override
    public String getOrCreateCustomerId(UUID userId) {
        return client.getOrCreateCustomerId(userId);
    }

    @Override
    public SavedCard saveCard(String customerId, String cardToken) {
        return client.saveCard(customerId, cardToken);
    }

    @Override
    public List<SavedCard> listCards(String customerId) {
        return client.listCards(customerId);
    }

    @Override
    public String createCardToken(String customerId, String cardId, String securityCode) {
        return client.createCardToken(customerId, cardId, securityCode);
    }

    @Override
    public void deleteCard(String customerId, String cardId) {
        client.deleteCard(customerId, cardId);
    }

    @Override
    public TransactionResult processPayment(PaymentRequest request) {
        Map<String, Object> mpRequest = new HashMap<>();
        mpRequest.put("orderId", request.getOrderId().toString());
        mpRequest.put("amount", request.getAmount());
        mpRequest.put("customerName", request.getCustomerName());
        mpRequest.put("customerEmail", request.getCustomerEmail());
        mpRequest.put("customerDocument", request.getCustomerDocument());
        mpRequest.put("customerPhone", request.getCustomerPhone());
        mpRequest.put("device_id", request.getDeviceId());
        mpRequest.put("payer_id", request.getCustomerId());
        mpRequest.put("payment_method_id", request.getPaymentMethodId() != null ? request.getPaymentMethodId() : request.getPaymentMethod());
        mpRequest.put("payment_method", request.getPaymentMethod());

        if (request.getToken() != null) {
            mpRequest.put("token", request.getToken());
        }
        if (request.getCardId() != null) {
            mpRequest.put("cardId", request.getCardId());
        }
        if (request.getInstallments() != null) {
            mpRequest.put("installments", request.getInstallments());
        }
        if (request.getIssuerId() != null) {
            mpRequest.put("issuer_id", request.getIssuerId());
        }

        // Compliance Mercado Pago - Itens
        if (request.getItems() != null && !request.getItems().isEmpty()) {
            List<Map<String, Object>> items = request.getItems().stream().map(item -> {
                Map<String, Object> i = new HashMap<>();
                i.put("id", item.getId());
                i.put("title", item.getTitle());
                i.put("description", item.getDescription());
                i.put("category_id", item.getCategoryId() != null ? item.getCategoryId() : "others");
                i.put("quantity", item.getQuantity());
                i.put("unit_price", item.getUnitPrice().doubleValue());
                return i;
            }).collect(Collectors.toList());
            mpRequest.put("items", items);
        }

        ServiceResult result = orchestrator.execute(ServiceType.PAYMENT, mpRequest, "PRODUCTION");
        return mapToTransactionResult(result);
    }

    @Override
    public TransactionResult refund(String externalId, BigDecimal amount) {
        Map<String, Object> request = new HashMap<>();
        request.put("action", "REFUND");
        request.put("paymentId", externalId);
        if (amount != null) request.put("amount", amount);

        ServiceResult result = orchestrator.execute(ServiceType.PAYMENT, request, "PRODUCTION");
        return mapToTransactionResult(result);
    }

    @Override
    public TransactionResult searchByReference(String externalReference) {
        Map<String, Object> request = new HashMap<>();
        request.put("action", "SEARCH");
        request.put("external_reference", externalReference);

        ServiceResult result = orchestrator.execute(ServiceType.PAYMENT, request, "PRODUCTION");
        return mapToTransactionResult(result);
    }

    @Override
    public TransactionResult getInstallments(BigDecimal amount, String bin, String paymentMethodId) {
        Map<String, Object> request = new HashMap<>();
        request.put("action", "GET_INSTALLMENTS");
        request.put("amount", amount);
        if (bin != null) request.put("bin", bin);
        if (paymentMethodId != null) request.put("payment_method_id", paymentMethodId);

        ServiceResult result = orchestrator.execute(ServiceType.PAYMENT, request, "PRODUCTION");
        return mapToTransactionResult(result);
    }

    @Override
    @SuppressWarnings("unchecked")
    public TransactionSearchResult searchTransactions(int page, int size) {
        Map<String, Object> request = new HashMap<>();
        request.put("action", "SEARCH");
        request.put("offset", page * size);
        request.put("limit", size);

        ServiceResult result = orchestrator.execute(ServiceType.PAYMENT, request, "PRODUCTION");
        
        if (result == null || !result.success()) {
            return TransactionSearchResult.builder()
                    .transactions(List.of())
                    .total(0)
                    .offset(page * size)
                    .limit(size)
                    .build();
        }

        Map<String, Object> payload = result.payload();
        List<Map<String, Object>> results = (List<Map<String, Object>>) payload.getOrDefault("results", List.of());
        Map<String, Object> paging = (Map<String, Object>) payload.getOrDefault("paging", Map.of());
        
        List<com.atelie.ecommerce.domain.payment.model.TransactionSummary> summaries = results.stream()
                .map(this::mapToTransactionSummary)
                .collect(Collectors.toList());

        return TransactionSearchResult.builder()
                .transactions(summaries)
                .total(paging.get("total") != null ? Long.parseLong(paging.get("total").toString()) : results.size())
                .offset(page * size)
                .limit(size)
                .build();
    }

    private com.atelie.ecommerce.domain.payment.model.TransactionSummary mapToTransactionSummary(Map<String, Object> map) {
        if (map == null) return null;
        
        return new com.atelie.ecommerce.domain.payment.model.TransactionSummary(
            map.get("id") != null ? map.get("id").toString() : null,
            map.get("external_reference") != null ? map.get("external_reference").toString() : null,
            (String) map.getOrDefault("status", "pending"),
            (String) map.get("status_detail"),
            (String) map.get("payment_method_id"),
            map.get("transaction_amount") != null ? new BigDecimal(map.get("transaction_amount").toString()) : null,
            map.get("date_created") != null ? java.time.OffsetDateTime.parse(map.get("date_created").toString()) : null,
            map.get("date_last_updated") != null ? java.time.OffsetDateTime.parse(map.get("date_last_updated").toString()) : null
        );
    }

    @Override
    public TransactionResult findByExternalId(String paymentId, boolean isLiveMode) {
        Map<String, Object> request = new HashMap<>();
        request.put("action", "GET");
        request.put("paymentId", paymentId);

        String environment = isLiveMode ? "PRODUCTION" : "SANDBOX";
        ServiceResult result = orchestrator.execute(ServiceType.PAYMENT, request, environment);
        
        TransactionResult tx = mapToTransactionResult(result);
        if (isLiveMode && tx != null) {
            return TransactionResult.builder()
                .externalId(tx.getExternalId())
                .externalReference(tx.getExternalReference())
                .status(tx.getStatus())
                .statusDetail(tx.getStatusDetail())
                .paymentMethodId(tx.getPaymentMethodId())
                .amount(tx.getAmount())
                .qrCode(tx.getQrCode())
                .qrCodeBase64(tx.getQrCodeBase64())
                .ticketUrl(tx.getTicketUrl())
                .error(tx.isError())
                .errorMessage(tx.getErrorMessage())
                .sandbox(false)
                .rawPayload(tx.getRawPayload())
                .build();
        }
        return tx;
    }

    private TransactionResult mapToTransactionResult(ServiceResult result) {
        if (result == null) return TransactionResult.builder().error(true).errorMessage("Resultado vazio do gateway.").build();
        
        Map<String, Object> payload = result.payload();
        return TransactionResult.builder()
                .externalId(payload.get("id") != null ? payload.get("id").toString() : null)
                .externalReference(payload.get("external_reference") != null ? payload.get("external_reference").toString() : null)
                .status((String) payload.getOrDefault("status", "pending"))
                .statusDetail((String) payload.get("status_detail"))
                .paymentMethodId((String) payload.get("payment_method_id"))
                .amount(payload.get("transaction_amount") != null ? new BigDecimal(payload.get("transaction_amount").toString()) : null)
                .qrCode((String) payload.get("qr_code"))
                .qrCodeBase64((String) payload.get("qr_code_base64"))
                .ticketUrl((String) payload.get("ticket_url"))
                .error(!result.success())
                .errorMessage((String) payload.get("message"))
                .rawPayload(payload)
                .build();
    }

    // ========== Assinaturas Recorrentes ==========

    @Override
    public String createSubscription(Map<String, Object> subscriptionData) {
        Map<String, Object> request = new HashMap<>();
        request.put("action", "CREATE_SUBSCRIPTION");
        request.putAll(subscriptionData);

        ServiceResult result = orchestrator.execute(ServiceType.PAYMENT, request, "PRODUCTION");
        
        if (result == null || !result.success()) {
            throw new RuntimeException("Falha ao criar assinatura no Mercado Pago: " + 
                (result != null ? result.payload().get("message") : "Resultado nulo"));
        }
        
        Map<String, Object> payload = result.payload();
        return (String) payload.get("id");
    }

    @Override
    public void cancelSubscription(String subscriptionId) {
        Map<String, Object> request = new HashMap<>();
        request.put("action", "CANCEL_SUBSCRIPTION");
        request.put("subscriptionId", subscriptionId);

        orchestrator.execute(ServiceType.PAYMENT, request, "PRODUCTION");
    }

    @Override
    public Map<String, Object> getSubscription(String subscriptionId) {
        Map<String, Object> request = new HashMap<>();
        request.put("action", "GET_SUBSCRIPTION");
        request.put("subscriptionId", subscriptionId);

        ServiceResult result = orchestrator.execute(ServiceType.PAYMENT, request, "PRODUCTION");
        
        if (result == null || !result.success()) {
            return Map.of();
        }
        return result.payload();
    }

    @Override
    public TransactionResult chargeSubscription(String subscriptionId, BigDecimal amount) {
        Map<String, Object> request = new HashMap<>();
        request.put("action", "CHARGE_SUBSCRIPTION");
        request.put("subscriptionId", subscriptionId);
        request.put("amount", amount);

        ServiceResult result = orchestrator.execute(ServiceType.PAYMENT, request, "PRODUCTION");
        return mapToTransactionResult(result);
    }
}
