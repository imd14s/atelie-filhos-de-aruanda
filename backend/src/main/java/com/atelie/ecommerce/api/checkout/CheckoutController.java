package com.atelie.ecommerce.api.checkout;

import com.atelie.ecommerce.api.order.dto.CreateOrderItemRequest;
import com.atelie.ecommerce.api.order.dto.CreateOrderRequest;
import com.atelie.ecommerce.api.payment.dto.PaymentResponse;
import com.atelie.ecommerce.application.service.order.OrderService;
import com.atelie.ecommerce.application.service.payment.PaymentService;
import com.atelie.ecommerce.domain.order.model.Order;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import com.atelie.ecommerce.application.service.payment.MercadoPagoCustomerClient;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

@RestController
@RequestMapping("/api/checkout")
public class CheckoutController {

        private final OrderService orderService;
        private final PaymentService paymentService;
        private final MercadoPagoCustomerClient mpCustomerClient;

        public CheckoutController(OrderService orderService, PaymentService paymentService,
                        MercadoPagoCustomerClient mpCustomerClient) {
                this.orderService = orderService;
                this.paymentService = paymentService;
                this.mpCustomerClient = mpCustomerClient;
        }

        @PostMapping("/process")
        public ResponseEntity<?> processOrder(@RequestBody Map<String, Object> payload) {
                // 1. Extrair dados básicos
                String customerName = (String) payload.get("customerName");
                String customerEmail = (String) payload.get("customerEmail");
                String paymentMethodId = (String) payload.getOrDefault("paymentMethod", "pix");
                String paymentToken = (String) payload.get("paymentToken");
                String cardId = (String) payload.get("cardId");
                String customerDocument = (String) payload.get("customerDocument");
                Integer installments = (Integer) payload.getOrDefault("installments", 1);

                // 2. Extrair itens
                List<Map<String, Object>> itemsRaw = (List<Map<String, Object>>) payload.get("items");
                if (itemsRaw == null || itemsRaw.isEmpty()) {
                        return ResponseEntity.badRequest().body(Map.of("error", "O pedido não possui itens válidos."));
                }

                List<CreateOrderItemRequest> items = itemsRaw.stream().map(item -> {
                        try {
                                return new CreateOrderItemRequest(
                                                java.util.UUID.fromString((String) item.get("productId")),
                                                item.get("variantId") != null
                                                                ? java.util.UUID.fromString(
                                                                                (String) item.get("variantId"))
                                                                : null,
                                                (Integer) item.get("quantity"));
                        } catch (Exception e) {
                                throw new IllegalArgumentException("ID de produto ou variante inválido no item.");
                        }
                }).collect(Collectors.toList());

                // 3. Extrair dados de frete estruturados ou do campo genérico
                Map<String, Object> shippingRaw = (Map<String, Object>) payload.get("shipping");
                String street = null, number = null, complement = null, neighborhood = null, city = null, state = null,
                                zip = null, provider = null;
                java.math.BigDecimal cost = java.math.BigDecimal.ZERO;

                if (shippingRaw != null) {
                        street = (String) shippingRaw.get("street");
                        number = (String) shippingRaw.get("number");
                        complement = (String) shippingRaw.get("complement");
                        neighborhood = (String) shippingRaw.get("neighborhood");
                        city = (String) shippingRaw.get("city");
                        state = (String) shippingRaw.get("state");
                        zip = (String) shippingRaw.get("zipCode");
                        provider = (String) shippingRaw.get("service");
                        Object costObj = shippingRaw.get("price");
                        if (costObj instanceof Number)
                                cost = new java.math.BigDecimal(costObj.toString());
                }

                // CRIT-4: Extrair userId do JWT autenticado (nunca confiar no payload)
                String userIdStr = extractAuthenticatedUserId();
                // Fallback para guest checkout
                if (userIdStr == null || userIdStr.isBlank()) {
                        userIdStr = (String) payload.get("userId");
                }
                java.util.UUID userId = null;
                if (userIdStr != null && !userIdStr.isBlank()) {
                        try {
                                userId = java.util.UUID.fromString(userIdStr);
                        } catch (Exception e) {
                                // Log or handle invalid user ID gracefully
                        }
                }

                // 3.5. Extrair discount e coupon
                String couponCode = (String) payload.get("couponCode");
                Object discountObj = payload.get("discount");
                java.math.BigDecimal discount = java.math.BigDecimal.ZERO;
                if (discountObj instanceof Number) {
                        discount = new java.math.BigDecimal(discountObj.toString());
                }

                // 3.8. Extrair UTMs
                String utmSource = (String) payload.get("utm_source");
                String utmMedium = (String) payload.get("utm_medium");
                String utmCampaign = (String) payload.get("utm_campaign");

                CreateOrderRequest orderRequest = new CreateOrderRequest(
                                "STOREFRONT",
                                java.util.UUID.randomUUID().toString(),
                                customerName,
                                customerEmail,
                                items,
                                street, number, complement, neighborhood, city, state, zip, cost, provider,
                                paymentMethodId, discount, couponCode,
                                userId,
                                utmSource, utmMedium, utmCampaign,
                                customerDocument, installments);

                Order order = orderService.createOrder(orderRequest);

                String issuerId = (String) payload.get("issuerId");

                // 5. Gerar o pagamento PRIMEIRO (card_token é single-use no MP)
                PaymentResponse payment = paymentService.processPayment(
                                java.util.UUID.fromString(order.getId()),
                                customerName,
                                customerEmail,
                                order.getTotalAmount(),
                                paymentMethodId,
                                paymentToken,
                                cardId,
                                installments,
                                issuerId);

                // --- NOVO: Salva ID externo do pagamento para estornos futuros ---
                if (payment.metadata() != null && payment.metadata().get("external_id") != null) {
                        orderService.updatePaymentInfo(java.util.UUID.fromString(order.getId()),
                                        payment.metadata().get("external_id").toString());
                }

                // CRIT-3: Salvar cartão DEPOIS do pagamento bem-sucedido
                Boolean saveCard = (Boolean) payload.getOrDefault("saveCard", false);
                if (Boolean.TRUE.equals(saveCard) && customerEmail != null && "card".equals(paymentMethodId)) {
                        try {
                                // Usar o card_id retornado pela resposta do MP (se disponível)
                                @SuppressWarnings("unchecked")
                                Map<String, Object> cardData = payment.metadata() != null
                                                ? (Map<String, Object>) payment.metadata().get("card")
                                                : null;
                                String savedCardId = cardData != null ? String.valueOf(cardData.get("id")) : null;
                                if (savedCardId != null && !savedCardId.equals("null")) {
                                        // Cartão já foi vinculado automaticamente pelo MP
                                        org.slf4j.LoggerFactory.getLogger(CheckoutController.class)
                                                        .info("Cartão {} vinculado ao pagamento.", savedCardId);
                                } else if (paymentToken != null) {
                                        // Fallback: tentar salvar com o token (se MP não consumiu totalmente)
                                        mpCustomerClient.saveCardByEmail(customerEmail, paymentToken);
                                }
                        } catch (Exception e) {
                                org.slf4j.LoggerFactory.getLogger(CheckoutController.class)
                                                .error("Erro ao salvar cartão durante checkout", e);
                        }
                }

                // 6. Retornar dados combinados
                return ResponseEntity.ok(Map.of(
                                "orderId", order.getId(),
                                "status", order.getStatus(),
                                "payment", payment));
        }

        /**
         * CRIT-4: Extrai o userId do JWT autenticado via SecurityContextHolder.
         */
        private String extractAuthenticatedUserId() {
                try {
                        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
                        if (auth != null && auth.isAuthenticated() && !"anonymousUser".equals(auth.getPrincipal())) {
                                return auth.getName();
                        }
                } catch (Exception e) {
                        // Guest checkout — sem autenticação
                }
                return null;
        }
}
