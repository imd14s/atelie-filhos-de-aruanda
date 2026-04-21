package com.atelie.ecommerce.application.dto.checkout;

import com.atelie.ecommerce.application.dto.payment.PaymentResponse;
import java.util.UUID;



/**
 * DTO profissional para resposta de Checkout.
 * Encapsula o ID do pedido e o status do pagamento.
 */
public record CheckoutResponse(
    UUID orderId,
    String status,
    PaymentResponse payment
) {}
