package com.atelie.ecommerce.domain.inventory;


import java.util.UUID;
public record StockAlertConfig(
    UUID tenantId,
    int threshold,
    boolean enabled,
    String emailNotification,
    boolean sendPushNotification
) {
    public static StockAlertConfig createDefault(UUID tenantId) {
        return new StockAlertConfig(tenantId, 10, true, null, false);
    }

    public StockAlertConfig withThreshold(int newThreshold) {
        return new StockAlertConfig(tenantId, newThreshold, enabled, emailNotification, sendPushNotification);
    }

    public StockAlertConfig withEnabled(boolean newEnabled) {
        return new StockAlertConfig(tenantId, threshold, newEnabled, emailNotification, sendPushNotification);
    }

    public boolean isLowStock(int currentStock) {
        return enabled && currentStock <= threshold;
    }
}