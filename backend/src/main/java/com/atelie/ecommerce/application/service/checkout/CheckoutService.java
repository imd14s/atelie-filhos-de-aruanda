package com.atelie.ecommerce.application.service.checkout;

import com.atelie.ecommerce.application.security.UserPrincipal;
import com.atelie.ecommerce.application.service.order.OrderService;
import com.atelie.ecommerce.application.service.payment.PaymentService;
import com.atelie.ecommerce.application.service.user.UserProfileService;
import com.atelie.ecommerce.domain.checkout.dto.CheckoutProcessRequest;
import com.atelie.ecommerce.domain.checkout.dto.CheckoutResult;
import com.atelie.ecommerce.domain.order.model.Order;
import com.atelie.ecommerce.domain.order.dto.CreateOrderRequest;
import com.atelie.ecommerce.domain.payment.model.PaymentRequest;
import com.atelie.ecommerce.domain.payment.model.PaymentResponse;
import com.atelie.ecommerce.domain.payment.model.PaymentMetadata;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import java.util.Objects;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * Serviço de orquestração de checkout unificado.
 * Responsável por garantir a atomicidade do processo de compra, desde a criação do pedido
 * até o processamento efetivo do pagamento e atualização do perfil do usuário.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class CheckoutService {

    private final OrderService orderService;
    private final PaymentService paymentService;
    private final UserProfileService userProfileService;
    private final CheckoutValidationService validationService;

    private static final Pattern XSS_PATTERN = Pattern.compile(
        "<[^>]*>|script|javascript|onerror|onload|onclick",
        Pattern.CASE_INSENSITIVE
    );
    
    private static final Pattern SQL_INJECTION_PATTERN = Pattern.compile(
        "\\b(SELECT|INSERT|UPDATE|DELETE|DROP|UNION|ALTER|CREATE|TRUNCATE)\\b|;|--|\\bxp_\\b|'\\s*or\\s*'",
        Pattern.CASE_INSENSITIVE
    );

    /**
     * Processa um checkout completo para um usuário autenticado.
     * Realiza a criação do pedido, processa o pagamento via gateway e registra movimentações.
     *
     * @param request Dados do checkout (itens, endereço, método de pagamento) - Domain Model
     * @param principal Dados do usuário autenticado no sistema
     * @return CheckoutResult contendo o ID do pedido e o status do pagamento
     */
    @Transactional
    public CheckoutResult processCheckout(CheckoutProcessRequest request, UserPrincipal principal) {
        log.info("Iniciando checkout para usuário: {}", (principal != null ? principal.getEmail() : "Anônimo"));
        
        // Validar entradas para segurança
        validateCheckoutInput(request);
        
        UUID authenticatedUserId = principal != null ? UUID.fromString(principal.getId()) : null;
        
        // Validações de negócio (Fase 6)
        validationService.validateProductsExistAndActive(request.items());
        validationService.validateCartLimits(request.items());
        validationService.validateStock(request.items());
        
        // Validar cupom se informado
        if (request.couponCode() != null && !request.couponCode().isBlank()) {
            List<String> productIds = request.items().stream()
                    .map(item -> item.productId() != null ? item.productId().toString() : null)
                    .filter(Objects::nonNull)
                    .collect(Collectors.toList());
            
            var couponValidation = validationService.validateCoupon(
                    request.couponCode(),
                    authenticatedUserId,
                    request.discount() != null ? request.discount() : BigDecimal.ZERO,
                    productIds
            );
            
            if (!couponValidation.valid()) {
                throw new IllegalArgumentException(couponValidation.message());
            }
        }

        // 1. Preparar itens do pedido
        List<CreateOrderRequest.OrderItem> items = request.items().stream()
                .map(item -> new CreateOrderRequest.OrderItem(
                        item.productId(),
                        item.variantId(),
                        item.quantity()))
                .collect(Collectors.toList());

        // 2. Extrair dados de frete
        BigDecimal shippingCost = request.shipping() != null && request.shipping().price() != null 
                ? request.shipping().price() : BigDecimal.ZERO;

        // 3. Criar o Pedido
        CreateOrderRequest orderRequest = new CreateOrderRequest(
                "STOREFRONT",
                UUID.randomUUID().toString(),
                request.customerName(),
                request.customerEmail(),
                items,
                request.shipping() != null ? request.shipping().street() : null,
                request.shipping() != null ? request.shipping().number() : null,
                request.shipping() != null ? request.shipping().complement() : null,
                request.shipping() != null ? request.shipping().neighborhood() : null,
                request.shipping() != null ? request.shipping().city() : null,
                request.shipping() != null ? request.shipping().state() : null,
                request.shipping() != null ? request.shipping().zipCode() : null,
                shippingCost,
                request.shipping() != null ? request.shipping().serviceId() : null,
                request.shipping() != null ? request.shipping().serviceId() : null,
                request.paymentMethod(),
                request.discount(),
                request.couponCode(),
                authenticatedUserId,
                request.utmSource(),
                request.utmMedium(),
                request.utmCampaign(),
                request.customerDocument(),
                request.customerPhone(),
                request.installments()
        );

        Order order = orderService.createOrder(orderRequest, principal);
        
        if (order == null || order.getId() == null) {
            throw new IllegalStateException("Falha ao criar pedido. Tente novamente.");
        }
        
        UUID orderId = UUID.fromString(order.getId());

        // 4. Atualizar perfil se necessário
        if (authenticatedUserId != null) {
            userProfileService.updateProfileIfMissing(
                    authenticatedUserId,
                    request.customerDocument(),
                    request.customerDocumentType(),
                    request.customerPhone());
        }

        // 5. Processar Pagamento
        BigDecimal finalTotal = order.getTotalAmount()
                .add(order.getShippingCost() != null ? order.getShippingCost() : BigDecimal.ZERO)
                .subtract(order.getDiscount() != null ? order.getDiscount() : BigDecimal.ZERO);

        String mpCustomerId = paymentService.getOrCreateCustomerId(authenticatedUserId);

        PaymentRequest paymentRequest = PaymentRequest.builder()
                .orderId(orderId)
                .amount(finalTotal)
                .customerName(request.customerName())
                .customerEmail(request.customerEmail())
                .customerDocument(request.customerDocument())
                .customerPhone(request.customerPhone())
                .customerId(mpCustomerId)
                .paymentMethod(request.paymentMethod())
                .paymentMethodId(request.paymentMethodId())
                .token(request.paymentToken())
                .cardId(request.cardId())
                .installments(request.installments())
                .issuerId(request.issuerId())
                .deviceId(request.deviceId())
                .addressStreet(order.getShippingStreet())
                .addressNumber(order.getShippingNumber())
                .addressZipCode(order.getShippingZipCode())
                .addressState(order.getShippingState())
                .items(order.getItems() != null ? order.getItems().stream().map(item -> PaymentRequest.PaymentItem.builder()
                        .id(item.getProductId())
                        .title(item.getProductName())
                        .quantity(item.getQuantity())
                        .unitPrice(item.getPrice())
                        .build()).collect(Collectors.toList()) : List.of())
                .build();

        PaymentResponse payment = paymentService.processPayment(paymentRequest);

        // 6. Vincular ID externo (Mercado Pago) ao Pedido
        if (payment.metadata() != null && payment.metadata().externalId() != null) {
            orderService.updatePaymentInfo(orderId, payment.metadata().externalId());
        }

        // 7. Salvar Cartão (Background — não deve falhar o checkout)
        handleCardSaving(request, payment, mpCustomerId);

        CheckoutResult.PaymentInfo paymentInfo = new CheckoutResult.PaymentInfo(
                payment.status(),
                "MERCADO_PAGO",
                payment.metadata() != null ? payment.metadata().externalId() : null,
                payment.metadata() != null ? payment.metadata().qrCode() : null,
                payment.metadata() != null ? payment.metadata().qrCodeBase64() : null,
                null,
                null,
                null
        );
        return new CheckoutResult(orderId, order.getStatus() != null ? order.getStatus().name() : "PENDING", paymentInfo);
    }

    private void handleCardSaving(CheckoutProcessRequest request, PaymentResponse payment, String mpCustomerId) {
        if (Boolean.TRUE.equals(request.saveCard()) && "card".equals(request.paymentMethod())) {
            try {
                PaymentMetadata.CardMetadata card = payment.metadata() != null ? payment.metadata().card() : null;
                String savedCardId = card != null ? card.id() : null;

                if (savedCardId != null && !savedCardId.equals("null")) {
                    log.info("Cartão {} vinculado ao pagamento com sucesso.", savedCardId);
                } else if (request.paymentToken() != null && mpCustomerId != null) {
                    paymentService.saveCard(mpCustomerId, request.paymentToken());
                    log.info("Solicitação de salvamento de cartão enviada.");
                }
            } catch (Exception e) {
                log.error("Erro ao salvar cartão: {}", e.getMessage());
            }
        }
    }

    private void validateCheckoutInput(CheckoutProcessRequest request) {
        // Validar nome do cliente
        if (request.customerName() == null || request.customerName().isBlank()) {
            throw new IllegalArgumentException("Nome do cliente é obrigatório");
        }
        
        // Validar XSS no nome
        if (XSS_PATTERN.matcher(request.customerName()).find()) {
            throw new IllegalArgumentException("Nome contém caracteres inválidos (XSS detectada)");
        }
        
        // Validar email
        if (request.customerEmail() == null || request.customerEmail().isBlank()) {
            throw new IllegalArgumentException("Email do cliente é obrigatório");
        }
        
        // Validar XSS e SQL Injection no email
        if (XSS_PATTERN.matcher(request.customerEmail()).find() || 
            SQL_INJECTION_PATTERN.matcher(request.customerEmail()).find()) {
            throw new IllegalArgumentException("Email contém caracteres inválidos");
        }
        
        // Validar método de pagamento
        if (request.paymentMethod() == null || request.paymentMethod().isBlank()) {
            throw new IllegalArgumentException("Método de pagamento é obrigatório");
        }
        
        // Validar método de pagamento permitido
        String method = request.paymentMethod().toLowerCase();
        if (!method.equals("pix") && !method.equals("card")) {
            throw new IllegalArgumentException("Método de pagamento inválido. Use 'pix' ou 'card'");
        }
        
        // Validar itens
        if (request.items() == null || request.items().isEmpty()) {
            throw new IllegalArgumentException("O pedido deve conter itens");
        }
        
        for (var item : request.items()) {
            if (item.quantity() == null || item.quantity() < 1) {
                throw new IllegalArgumentException("Quantidade inválida: deve ser maior que 0");
            }
            if (item.productId() == null) {
                throw new IllegalArgumentException("ID do produto é obrigatório");
            }
        }
        
        // Validar preço total se presente
        if (request.discount() != null && request.discount().compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("Desconto não pode ser negativo");
        }
        
        // Validar método de pagamento no item (se aplicável)
        for (var item : request.items()) {
            if (item.quantity() != null && item.quantity() < 1) {
                throw new IllegalArgumentException("Quantidade inválida: deve ser maior que 0");
            }
        }
        
        // Validar shipping se presente
        if (request.shipping() != null && request.shipping().price() != null) {
            if (request.shipping().price().compareTo(BigDecimal.ZERO) < 0) {
                throw new IllegalArgumentException("Preço do frete não pode ser negativo");
            }
        }
    }
}
