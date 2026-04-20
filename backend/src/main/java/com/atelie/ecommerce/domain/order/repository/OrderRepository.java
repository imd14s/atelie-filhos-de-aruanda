package com.atelie.ecommerce.domain.order.repository;

import com.atelie.ecommerce.domain.order.model.Order;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface OrderRepository {
	Optional<Order> findById(String id);
	Optional<Order> findByExternalIdAndSource(String externalId, String source);
	List<Order> findByUserId(String userId);
	List<Order> findByUserIdOrderByCreatedAtDesc(String userId);
	org.springframework.data.domain.Page<Order> findByUserId(String userId, org.springframework.data.domain.Pageable pageable);
	List<Order> findAll();
	org.springframework.data.domain.Page<Order> findAll(org.springframework.data.domain.Pageable pageable);

	java.math.BigDecimal sumTotalSales();
	Long countPendingOrders();
	List<Order> findByCreatedAtAfter(OffsetDateTime date);
	List<Order> findOrdersWithExpiredDocuments(OffsetDateTime now);

	java.math.BigDecimal sumTotalSalesByAffiliate(UUID affiliateId);
	Integer countOrdersByAffiliate(UUID affiliateId);

	Order save(Order order);
	void deleteAll();
}
