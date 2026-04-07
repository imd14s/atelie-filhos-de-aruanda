package com.atelie.ecommerce.domain.subscription.model;

public enum SubscriptionContentType {
    PRODUCTS_ONLY("Apenas Produtos"),
    COUPONS_ONLY("Apenas Cupons"),
    PRODUCTS_AND_COUPONS("Produtos + Cupons");

    private final String label;

    SubscriptionContentType(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    public static SubscriptionContentType fromString(String type) {
        if (type == null) {
            return PRODUCTS_ONLY;
        }
        try {
            return SubscriptionContentType.valueOf(type.toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Tipo de conteúdo inválido: " + type);
        }
    }
}
