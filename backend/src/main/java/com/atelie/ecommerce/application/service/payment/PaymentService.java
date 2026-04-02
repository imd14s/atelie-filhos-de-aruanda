package com.atelie.ecommerce.application.service.payment;

import com.atelie.ecommerce.api.payment.dto.PaymentResponse;
import com.atelie.ecommerce.api.serviceengine.ServiceOrchestrator;
import com.atelie.ecommerce.api.serviceengine.ServiceResult;
import com.atelie.ecommerce.application.service.payment.dto.CreatePixPaymentRequest;
import com.atelie.ecommerce.domain.service.model.ServiceType;
import com.atelie.ecommerce.domain.order.model.Order;
import com.atelie.ecommerce.domain.order.repository.OrderRepository;
import com.atelie.ecommerce.api.common.exception.NotFoundException;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Serviço de fachada para gestão de pagamentos e comunicação com gateways.
 * Centraliza a lógica de processamento de cobranças, criação de clientes e segurança "Zero Trust".
 */
@Service
public class PaymentService {

    private final ServiceOrchestrator orchestrator;
    private final com.atelie.ecommerce.domain.payment.port.PaymentGatewayPort gatewayPort;
    private final OrderRepository orderRepository;

    /**
     * Construtor para injeção de dependências do serviço de pagamento.
     *
     * @param orchestrator Orquestrador de microserviços/motores
     * @param gatewayPort Porta de domínio para o gateway de pagamento (Mercado Pago, etc)
     * @param orderRepository Repositório de pedidos para validação Zero Trust
     */
    public PaymentService(ServiceOrchestrator orchestrator, 
                          com.atelie.ecommerce.domain.payment.port.PaymentGatewayPort gatewayPort, OrderRepository orderRepository) {
        this.orchestrator = orchestrator;
        this.gatewayPort = gatewayPort;
        this.orderRepository = orderRepository;
    }

    public PaymentResponse createPixPayment(UUID orderId, String customerName, String customerEmail,
            BigDecimal amount, String customerDocument) {
        return processPayment(orderId, customerName, customerEmail, amount, "pix", null, null, null, null, null, customerDocument, null, null, null, null, null, null);
    }

    /**
     * Processa um pagamento para um pedido específico.
     * Implementa segurança "Zero Trust" validando o montante do pedido no banco de dados
     * e verificando a propriedade do pedido em relação ao usuário autenticado.
     *
     * @param orderId ID do pedido
     * @param customerName Nome do cliente
     * @param customerEmail E-mail do cliente
     * @param amountFromRequest Valor enviado pelo cliente (será validado contra o banco)
     * @param paymentMethod Método de pagamento (pix, card, etc)
     * @param paymentMethodId ID do método específico (brl, card_visa, etc)
     * @param paymentToken Token de pagamento (para cartões)
     * @param cardId ID do cartão salvo (para one-click buy)
     * @param installments Número de parcelas
     * @param issuerId ID do emissor do cartão
     * @param customerDocument Documento do cliente (CPF/CNPJ)
     * @param orderItems Itens do pedido para detalhamento no gateway
     * @param deviceId ID do dispositivo (anti-fraude)
     * @param customerPhone Telefone do cliente
     * @param shipping Dados de frete
     * @param customerId ID do cliente no gateway
     * @param securityCode Código de segurança (CVC)
     * @return PaymentResponse contendo o status e detalhes da transação
     */
    public PaymentResponse processPayment(UUID orderId, String customerName, String customerEmail,
            BigDecimal amountFromRequest, String paymentMethod, String paymentMethodId, String paymentToken, String cardId,
            Integer installments, String issuerId, String customerDocument, 
            java.util.List<com.atelie.ecommerce.domain.order.model.OrderItem> orderItems, String deviceId,
            String customerPhone, com.atelie.ecommerce.api.checkout.dto.CheckoutShippingRequest shipping,
            String customerId, String securityCode) {

        // ZERO TRUST: Buscar o pedido no banco para garantir o valor real
        Order order = orderRepository.findById(orderId.toString())
                .orElseThrow(() -> new NotFoundException("Pedido não encontrado ID: " + orderId));
        
        BigDecimal actualAmount = order.getFinalTotal();
        
        // ZERO TRUST: Garantir que o pedido pertence ao usuário autenticado
        org.springframework.security.core.Authentication auth = org.springframework.security.core.context.SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.isAuthenticated() && !auth.getPrincipal().equals("anonymousUser")) {
            String authenticatedEmail = auth.getName();
            // Note: Order.userId is String, auth.getName() is email. 
            // We should check if order.customerEmail matches or fetch the userId.
            if (order.getCustomerEmail() != null && !order.getCustomerEmail().equals(authenticatedEmail)) {
                // Se o email do pedido não coincide com o do token, bloquear.
                org.slf4j.LoggerFactory.getLogger(PaymentService.class).warn(
                    "[SECURITY-ALERT] Tentativa de pagamento de pedido de outro usuário! Autenticado: {}, Dono do Pedido: {}",
                    authenticatedEmail, order.getCustomerEmail()
                );
                throw new com.atelie.ecommerce.api.common.exception.ForbiddenException("Você não tem permissão para pagar este pedido.");
            }
        }
        
        // Log de aviso se houver discrepância (tentativa de fraude ou erro de sync)
        if (amountFromRequest != null && amountFromRequest.compareTo(actualAmount) != 0) {
            org.slf4j.LoggerFactory.getLogger(PaymentService.class).warn(
                "[SECURITY-ALERT] Discrepância de valor detectada! Frontend enviou: {}, Backend calculado: {}. Usando Backend.",
                amountFromRequest, actualAmount
            );
        }

        Map<String, Object> request = new HashMap<>();
        request.put("orderId", orderId.toString());
        request.put("customerName", customerName);
        request.put("customerEmail", customerEmail);
        request.put("customerDocument", customerDocument);
        request.put("customerPhone", customerPhone);
        request.put("amount", actualAmount);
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
        request.put("payment_method_id", paymentMethodId != null ? paymentMethodId : paymentMethod);
        request.put("payment_method", paymentMethod);

        if (paymentToken != null) {
            request.put("token", paymentToken);
        } else if (cardId != null && customerId != null) {
            // Tokenização automática no backend para canais que não tokenizaram no frontend (ex: One-Click)
            org.slf4j.LoggerFactory.getLogger(PaymentService.class).info(">>>> [PAYMENT-DEBUG] Tokenizing cardId {} for customerId {}", cardId, customerId);
            String generatedToken = gatewayPort.createCardToken(customerId, cardId, securityCode);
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
                actualAmount,
                isSandbox,
                result.payload());
    }

    public PaymentResponse createPixPayment(CreatePixPaymentRequest req) {
        return createPixPayment(req.orderId(), "Cliente", req.email(), req.amount(), null);
    }

    public String getOrCreateCustomerId(UUID userId) {
        return gatewayPort.getOrCreateCustomerId(userId);
    }

    public void saveCard(String customerId, String cardToken) {
        gatewayPort.saveCard(customerId, cardToken);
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
