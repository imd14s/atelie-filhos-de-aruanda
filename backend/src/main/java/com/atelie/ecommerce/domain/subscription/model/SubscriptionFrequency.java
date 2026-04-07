package com.atelie.ecommerce.domain.subscription.model;

import java.math.BigDecimal;

public enum SubscriptionFrequency {
    WEEKLY(7, "Semanal", 5.00),
    BIWEEKLY(15, "Quinzenal", 10.00),
    MONTHLY(30, "Mensal", 15.00);

    private final int days;
    private final String label;
    private final double discountPercentage;

    SubscriptionFrequency(int days, String label, double discountPercentage) {
        this.days = days;
        this.label = label;
        this.discountPercentage = discountPercentage;
    }

    public int getDays() {
        return days;
    }

    public String getLabel() {
        return label;
    }

    public BigDecimal getDiscountPercentage() {
        return new BigDecimal(String.valueOf(discountPercentage));
    }

    public static SubscriptionFrequency fromString(String frequency) {
        if (frequency == null) {
            return null;
        }
        try {
            return SubscriptionFrequency.valueOf(frequency.toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Frequência inválida: " + frequency);
        }
    }
}
