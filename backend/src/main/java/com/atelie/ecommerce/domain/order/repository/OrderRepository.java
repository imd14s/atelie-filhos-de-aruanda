package com.atelie.ecommerce.domain.order.repository;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import com.atelie.ecommerce.domain.order.model.Order;

public interface OrderRepository {
	Optional<Order> findById(String identifier);

	Optional<Order> findByIdWithDetails(String identifier);

	Optional<Order> findByOrderNumberAndSource(String orderNumber, String source);

	Optional<Order> findByShippingIdExternal(String shippingIdExternal);

	Optional<Order> findByTrackingCode(String trackingCode);

	List<Order> findByUserId(String userId);

	List<Order> findByUserIdOrderByCreatedAtDesc(String userId);

	Page<Order> findByUserId(String userId, Pageable pageable);

	List<Order> findAll();

	Page<Order> findAll(Pageable pageable);

	BigDecimal sumTotalSales();

	Long countPendingOrders();

	List<Order> findByCreatedAtAfter(OffsetDateTime date);

	List<Order> findOrdersWithExpiredDocuments(OffsetDateTime currentDateTime);

	BigDecimal sumProductSubtotalByAffiliate(UUID affiliateId);

	Integer countOrdersByAffiliate(UUID affiliateId);

	Order save(Order order);

	void deleteAll();

	/**
	 * Links past guest orders (created without an account, identified only by
	 * the checkout e-mail) to a newly verified account. Runs once when the
	 * account e-mail is verified, so the customer sees the full purchase
	 * history made as a visitor.
	 *
	 * @param email  verified account e-mail
	 * @param userId id of the account
	 * @return number of orders linked to the account
	 */
	int linkGuestOrdersByEmail(String email, String userId);
}
