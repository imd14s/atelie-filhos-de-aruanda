package com.atelie.ecommerce.application.dto.order;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

import com.atelie.ecommerce.domain.order.model.OrderStatus;



public record OrderResponse(
        UUID id,
        OrderStatus status,
        String source,
        String externalId,
        String customerName,
        BigDecimal totalAmount,
        BigDecimal shippingCost,
        String shippingAddress,
        String shippingProvider,
        String shippingServiceId,
        String paymentMethod,
        String paymentStatus,
        BigDecimal discount,
        OffsetDateTime createdAt,
        List<OrderItemResponse> items,
        String invoiceUrl,
        String labelUrlMe,
        String labelUrlCustom,
        String trackingCode,
        String shippingIdExternal,
        String cancelReason,
        String reverseTrackingCode,
        String customerEmail,
        String customerDocument,
        String customerPhone,
        Integer installments) {
}
