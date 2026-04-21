package com.atelie.ecommerce.application.dto.admin;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

import com.atelie.ecommerce.domain.order.model.OrderStatus;



/**
 * DTO para resumo de pedido na listagem administrativa.
 * Otimizado para visualização em tabelas, reduzindo o payload de resposta.
 */
public record AdminOrderSummaryResponse(
    String id,
    String customerName,
    String customerEmail,
    OrderStatus status,
    BigDecimal totalAmount,
    BigDecimal finalTotal,
    OffsetDateTime createdAt,
    String paymentMethod,
    String shippingProvider,
    String trackingCode
) {
}
