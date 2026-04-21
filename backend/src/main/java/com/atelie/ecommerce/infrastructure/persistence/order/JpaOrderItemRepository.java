package com.atelie.ecommerce.infrastructure.persistence.order;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import com.atelie.ecommerce.infrastructure.persistence.order.OrderItemEntity;

@Repository
public interface JpaOrderItemRepository extends JpaRepository<OrderItemEntity, UUID> {

        @Query("SELECT oi.productName, SUM(oi.quantity) "
                        +
                        "FROM OrderItemEntity oi " +
                        "JOIN oi.order o " +
                        "WHERE o.createdAt >= :startDate " +
                        "AND o.status IN ('PAID', 'SHIPPED', 'DELIVERED') " +
                        "GROUP BY oi.productName " +
                        "ORDER BY SUM(oi.quantity) DESC")
        List<Object[]> findTopSellingProductsRaw(
                        @Param("startDate") OffsetDateTime startDate, Pageable pageable);

        boolean existsByProductId(UUID productId);
}
