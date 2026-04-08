package com.atelie.ecommerce.application.dto.analytics;

import java.math.BigDecimal;
import java.util.List;

/**
 * DTO para o perfil analítico de um cliente.
 */
public record CustomerProfileResponse(
        String id,
        String name,
        String email,
        String memberSince,
        BigDecimal totalSpent,
        long totalOrders,
        BigDecimal averageTicket,
        List<CustomerOrder> recentOrders,
        List<CustomerFavoriteItem> favoritedItems,
        List<CustomerCartItem> currentCart,
        List<CustomerFavoriteItem> recentViews) {
    public record CustomerOrder(
            String id,
            String date,
            String status,
            BigDecimal totalAmount,
            int itemCount,
            BigDecimal discount,
            BigDecimal shippingCost
    ) {}
}
