package com.atelie.ecommerce.infrastructure.persistence.order;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.UUID;

@Repository
public interface OrderJpaRepository extends JpaRepository<OrderEntity, UUID> {
    
    @Modifying
    @Transactional
    @Query("UPDATE OrderEntity o SET o.user = null WHERE o.user.id = :userId")
    void nullifyUserId(UUID userId);

    // Soma o total de vendas (apenas pedidos pagos ou entregues)
    @Query("SELECT COALESCE(SUM(o.totalAmount), 0) FROM OrderEntity o WHERE o.status IN ('PAID', 'SHIPPED', 'DELIVERED')")
    BigDecimal sumTotalSales();

    // Conta quantos pedidos estão pendentes
    @Query("SELECT COUNT(o) FROM OrderEntity o WHERE o.status = 'PENDING'")
    long countPendingOrders();

    long countByStatusNot(com.atelie.ecommerce.domain.order.model.OrderStatus status);

    java.util.List<OrderEntity> findByCreatedAtAfter(java.time.Instant date);

    java.util.Optional<OrderEntity> findByExternalIdAndSource(String externalId, String source);

    @Query("SELECT COUNT(o) > 0 FROM OrderEntity o JOIN o.items i WHERE o.user.id = :userId AND o.status = :status AND i.product.id = :productId")
    boolean existsByUserIdAndStatusAndProductId(UUID userId, String status, UUID productId);

    java.util.List<OrderEntity> findByUserIdOrderByCreatedAtDesc(UUID userId);

    @Query("SELECT o FROM OrderEntity o WHERE o.documentExpiryDate <= :now")
    java.util.List<OrderEntity> findOrdersWithExpiredDocuments(java.time.Instant now);
}
