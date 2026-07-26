package com.atelie.ecommerce.application.dto.shipping;

public record MelhorEnvioLabelResponse(
    String id,
    String status,
    String trackingCode,
    String protocol,
    String labelUrl,
    String previewUrl,
    String error,
    String message
) {
}
