package com.atelie.ecommerce.api.checkout;

import com.atelie.ecommerce.api.checkout.dto.CheckoutItemRequest;
import com.atelie.ecommerce.api.checkout.dto.CheckoutProcessRequest;
import com.atelie.ecommerce.api.checkout.dto.CheckoutShippingRequest;
import com.atelie.ecommerce.api.order.dto.CreateOrderItemRequest;
import com.atelie.ecommerce.api.order.dto.CreateOrderRequest;
import com.atelie.ecommerce.api.payment.dto.PaymentResponse;
import com.atelie.ecommerce.application.service.order.OrderService;
import com.atelie.ecommerce.application.service.payment.PaymentService;
import com.atelie.ecommerce.application.service.user.UserProfileService;
import com.atelie.ecommerce.domain.order.model.Order;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

import com.atelie.ecommerce.application.service.payment.MercadoPagoCustomerClient;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

@RestController
@RequestMapping("/api/checkout")
public class CheckoutController {

        private final OrderService orderService;
        private final PaymentService paymentService;
        private final MercadoPagoCustomerClient mpCustomerClient;
        private final UserProfileService userProfileService;

        public CheckoutController(OrderService orderService, PaymentService paymentService,
                        MercadoPagoCustomerClient mpCustomerClient, UserProfileService userProfileService) {
                this.orderService = orderService;
                this.paymentService = paymentService;
                this.mpCustomerClient = mpCustomerClient;
                this.userProfileService = userProfileService;
        }

        @PostMapping("/process")
        public ResponseEntity<?> processOrder(@Valid @RequestBody CheckoutProcessRequest request) {
                // 1. Converter itens do DTO
                List<CreateOrderItemRequest> items = request.items().stream()
                                .map(item -> new CreateOrderItemRequest(
                                                item.productId(),
                                                item.variantId(),
                                                item.quantity()))
                                .collect(Collectors.toList());

                // 2. Extrair dados de frete
                CheckoutShippingRequest shipping = request.shipping();
                String street = null, number = null, complement = null, neighborhood = null,
                                city = null, state = null, zip = null, provider = null;
                BigDecimal cost = BigDecimal.ZERO;

                if (shipping != null) {
                        street = shipping.street();
                        number = shipping.number();
                        complement = shipping.complement();
                        neighborhood = shipping.neighborhood();
                        city = shipping.city();
                        state = shipping.state();
                        zip = shipping.zipCode();
                        provider = shipping.serviceId();
                        if (shipping.price() != null) {
                                cost = shipping.price();
                        }
                }

                // 3. Extrair userId do JWT autenticado (nunca confiar no payload)
                String userIdStr = extractAuthenticatedUserId();
                UUID userId = null;
                if (userIdStr != null && !userIdStr.isBlank()) {
                        try {
                                userId = UUID.fromString(userIdStr);
                        } catch (Exception e) {
                                // Log or handle invalid user ID gracefully
                        }
                }

                CreateOrderRequest orderRequest = new CreateOrderRequest(
                                "STOREFRONT",
                                UUID.randomUUID().toString(),
                                request.customerName(),
                                request.customerEmail(),
                                items,
                                street, number, complement, neighborhood, city, state, zip, cost, provider,
                                shipping != null ? shipping.serviceId() : null, // shippingServiceId
                                request.paymentMethod(), request.discount(), request.couponCode(),
                                userId,
                                request.utm_source(), request.utm_medium(), request.utm_campaign(),
                                request.customerDocument(), request.customerPhone(), request.installments());

                Order order = orderService.createOrder(orderRequest);

                // 3.5 Atualizar perfil se faltar dados (e se usuário estiver logado)
                if (userId != null) {
                        userProfileService.updateProfileIfMissing(
                                        userId,
                                        request.customerDocument(),
                                        request.customerDocumentType(),
                                        request.customerPhone());
                }

                // 4. Calcular valor real total (Subtotal + Frete - Desconto)
                BigDecimal finalTotal = order.getTotalAmount()
                                .add(order.getShippingCost() != null ? order.getShippingCost() : BigDecimal.ZERO)
                                .subtract(order.getDiscount() != null ? order.getDiscount() : BigDecimal.ZERO);

                // 4.5 Recuperar Customer ID do Mercado Pago (Obrigatório para cartão salvo)
                String mpCustomerId = mpCustomerClient.getOrCreateCustomerId(userId);

                // 5. Gerar o pagamento (card_token é single-use no MP)
                PaymentResponse payment = paymentService.processPayment(
                                UUID.fromString(order.getId().toString()),
                                request.customerName(),
                                request.customerEmail(),
                                finalTotal,
                                request.paymentMethod(),
                                request.paymentMethodId(),
                                request.paymentToken(),
                                request.cardId(),
                                request.installments(),
                                request.issuerId(),
                                request.customerDocument(),
                                order.getItems(),
                                request.deviceId(),
                                request.customerPhone(),
                                request.shipping(),
                                mpCustomerId,
                                request.securityCode());

                // 5. Salva ID externo do pagamento para estornos futuros
                if (payment.metadata() != null && payment.metadata().get("external_id") != null) {
                        orderService.updatePaymentInfo(UUID.fromString(order.getId().toString()),
                                        payment.metadata().get("external_id").toString());
                }

                // 6. Salvar cartão DEPOIS do pagamento bem-sucedido
                if (Boolean.TRUE.equals(request.saveCard()) && request.customerEmail() != null
                                && "card".equals(request.paymentMethod())) {
                        try {
                                @SuppressWarnings("unchecked")
                                Map<String, Object> cardData = payment.metadata() != null
                                                ? (Map<String, Object>) payment.metadata().get("card")
                                                : null;
                                String savedCardId = cardData != null ? String.valueOf(cardData.get("id")) : null;
                                if (savedCardId != null && !savedCardId.equals("null")) {
                                        org.slf4j.LoggerFactory.getLogger(CheckoutController.class)
                                                        .info("Cartão {} vinculado ao pagamento com sucesso.", savedCardId);
                                } else if (request.paymentToken() != null) {
                                        mpCustomerClient.saveCardByEmail(request.customerEmail(), request.paymentToken());
                                        org.slf4j.LoggerFactory.getLogger(CheckoutController.class)
                                                        .info("Solicitação de salvamento de cartão enviada para o e-mail: {}", request.customerEmail());
                                }
                        } catch (Exception e) {
                                org.slf4j.LoggerFactory.getLogger(CheckoutController.class)
                                                .error("Falha ao salvar cartão durante o checkout (não impede a conclusão do pedido): {}", e.getMessage());
                        }
                }

                // 7. Retornar dados combinados
                return ResponseEntity.ok(Map.of(
                                "orderId", order.getId().toString(),
                                "status", (order.getStatus() != null ? order.getStatus().name() : "PENDING"),
                                "payment", payment));
        }

        /**
         * Extrai o userId do JWT autenticado via SecurityContextHolder.
         */
        private String extractAuthenticatedUserId() {
                try {
                        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
                        if (auth != null && auth.isAuthenticated() && !"anonymousUser".equals(auth.getPrincipal())) {
                                if (auth.getPrincipal() instanceof com.atelie.ecommerce.infrastructure.security.UserPrincipal principal) {
                                        return principal.getId();
                                }
                                return auth.getName();
                        }
                } catch (Exception e) {
                        // Guest checkout — sem autenticação
                }
                return null;
        }
}
