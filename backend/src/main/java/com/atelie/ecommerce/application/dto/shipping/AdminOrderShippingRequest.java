package com.atelie.ecommerce.application.dto.shipping;

public record AdminOrderShippingRequest(
    String trackingCode,
    String labelUrlCustom
) {
}
