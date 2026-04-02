package com.atelie.ecommerce.api.checkout.dto;

import com.atelie.ecommerce.api.payment.dto.PaymentResponse;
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
