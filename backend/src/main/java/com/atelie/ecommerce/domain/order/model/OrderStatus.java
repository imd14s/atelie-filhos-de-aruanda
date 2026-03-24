package com.atelie.ecommerce.domain.order.model;

public enum OrderStatus {
    PENDING,
    PAID,
    SHIPPED,
    OUT_FOR_DELIVERY,
    DELIVERED,
    CANCELED;

    public static OrderStatus fromSafeString(String status) {
        if (status == null) return PENDING;
        String normalized = status.toUpperCase().trim();
        
        if (normalized.equals("CANCELLED")) return CANCELED;
        if (normalized.equals("ABANDONED")) return CANCELED;
        
        try {
            return OrderStatus.valueOf(normalized);
        } catch (IllegalArgumentException e) {
            return PENDING;
        }
    }
}
