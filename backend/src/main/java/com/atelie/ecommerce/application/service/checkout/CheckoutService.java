package com.atelie.ecommerce.application.service.checkout;

import com.atelie.ecommerce.api.checkout.dto.CheckoutProcessRequest;
import com.atelie.ecommerce.api.checkout.dto.CheckoutResponse;
import com.atelie.ecommerce.api.common.exception.NotFoundException;
import com.atelie.ecommerce.api.order.dto.CreateOrderItemRequest;
import com.atelie.ecommerce.api.order.dto.CreateOrderRequest;
import com.atelie.ecommerce.api.payment.dto.PaymentResponse;
import com.atelie.ecommerce.application.security.UserPrincipal;
import com.atelie.ecommerce.application.service.order.OrderService;
import com.atelie.ecommerce.application.service.payment.PaymentService;
import com.atelie.ecommerce.application.service.user.UserProfileService;
import com.atelie.ecommerce.domain.catalog.model.ProductVariant;
import com.atelie.ecommerce.domain.catalog.repository.ProductVariantRepository;
import com.atelie.ecommerce.domain.order.model.Order;
import com.atelie.ecommerce.domain.payment.model.PaymentRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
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

    /**
     * Processa um checkout completo para um usuário autenticado.
     * Realiza a criação do pedido, processa o pagamento via gateway e registra movimentações.
     *
     * @param request Dados do checkout (itens, endereço, método de pagamento)
     * @param principal Dados do usuário autenticado no sistema
     * @return CheckoutResponse contendo o ID do pedido e o status do pagamento
     */
    @Transactional
    public CheckoutResponse processCheckout(CheckoutProcessRequest request, UserPrincipal principal) {
        log.info("Iniciando checkout para usuário: {}", (principal != null ? principal.getEmail() : "Anônimo"));
        
        UUID authenticatedUserId = principal != null ? UUID.fromString(principal.getId()) : null;

        // 1. Preparar itens do pedido
        List<CreateOrderItemRequest> items = request.items().stream()
                .map(item -> new CreateOrderItemRequest(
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
                request.utm_source(),
                request.utm_medium(),
                request.utm_campaign(),
                request.customerDocument(),
                request.customerPhone(),
                request.installments()
        );

        Order order = orderService.createOrder(orderRequest, principal);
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
                .items(order.getItems().stream().map(item -> PaymentRequest.PaymentItem.builder()
                        .id(item.getProductId())
                        .title(item.getProductName())
                        .quantity(item.getQuantity())
                        .unitPrice(item.getPrice())
                        .build()).collect(Collectors.toList()))
                .build();

        PaymentResponse payment = paymentService.processPayment(paymentRequest);

        // 6. Vincular ID externo (Mercado Pago) ao Pedido
        if (payment.metadata() != null && payment.metadata().get("external_id") != null) {
            orderService.updatePaymentInfo(orderId, payment.metadata().get("external_id").toString());
        }

        // 7. Salvar Cartão (Background — não deve falhar o checkout)
        handleCardSaving(request, payment, mpCustomerId);

        return new CheckoutResponse(orderId, order.getStatus() != null ? order.getStatus().name() : "PENDING", payment);
    }

    @SuppressWarnings("unchecked")
    private void handleCardSaving(CheckoutProcessRequest request, PaymentResponse payment, String mpCustomerId) {
        if (Boolean.TRUE.equals(request.saveCard()) && "card".equals(request.paymentMethod())) {
            try {
                Map<String, Object> cardData = payment.metadata() != null
                        ? (Map<String, Object>) payment.metadata().get("card") : null;
                String savedCardId = cardData != null ? String.valueOf(cardData.get("id")) : null;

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
}
