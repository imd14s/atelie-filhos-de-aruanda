package com.atelie.ecommerce.domain.order.model;

public record OrderReverseLabelVO(
    String trackingCode,
    String labelUrl,
    boolean error,
    String message
) {}
