package com.atelie.ecommerce.application.dto.order;

import java.time.OffsetDateTime;

import com.atelie.ecommerce.domain.order.model.OrderStatus;

public record OrderStatusHistoryItem(OrderStatus status, String description, OffsetDateTime createdAt) {}
