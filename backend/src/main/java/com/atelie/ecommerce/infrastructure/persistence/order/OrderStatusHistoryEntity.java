package com.atelie.ecommerce.infrastructure.persistence.order;

import java.time.OffsetDateTime;
import java.util.UUID;

import jakarta.persistence.*;

import com.atelie.ecommerce.domain.order.model.OrderStatus;

@Entity
@Table(name = "order_status_history", indexes = {
    @Index(name = "idx_osh_order", columnList = "order_id"),
    @Index(name = "idx_osh_created", columnList = "created_at")
})
public class OrderStatusHistoryEntity {

    @Id
    @Column(name = "id")
    private UUID id;

    @Column(name = "order_id", nullable = false)
    private UUID orderId;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private OrderStatus status;

    @Column(name = "created_at", nullable = false)
    private OffsetDateTime createdAt;

    @Column(name = "description", columnDefinition = "TEXT")
    private String description;

    public OrderStatusHistoryEntity() {}

    @PrePersist
    protected void onCreate() {
        if (id == null) id = UUID.randomUUID();
        if (createdAt == null) createdAt = OffsetDateTime.now();
    }

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    public UUID getOrderId() { return orderId; }
    public void setOrderId(UUID orderId) { this.orderId = orderId; }
    public OrderStatus getStatus() { return status; }
    public void setStatus(OrderStatus status) { this.status = status; }
    public OffsetDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(OffsetDateTime createdAt) { this.createdAt = createdAt; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
}
