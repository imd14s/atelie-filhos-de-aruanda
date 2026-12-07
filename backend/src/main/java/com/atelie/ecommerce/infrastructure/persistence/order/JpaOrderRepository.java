package com.atelie.ecommerce.infrastructure.persistence.order;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import com.atelie.ecommerce.domain.order.model.OrderStatus;

@Repository
public interface JpaOrderRepository extends JpaRepository<OrderEntity, UUID> {

	@Modifying
	@Transactional
	@Query("UPDATE OrderEntity o SET o.user = null WHERE o.user.id = :userId")
	void nullifyUserId(UUID userId);

	@org.springframework.data.jpa.repository.EntityGraph(attributePaths = {"items", "items.product", "items.variant",
		"items.variant.media", "user"})
	@Query("SELECT o FROM OrderEntity o WHERE o.id = :id")
	java.util.Optional<OrderEntity> findByIdWithItems(@org.springframework.data.repository.query.Param("id") UUID id);

	@Query("SELECT SUM(COALESCE(o.totalAmount, 0) + COALESCE(o.shippingCost, 0) - COALESCE(o.discount, 0)) FROM OrderEntity o WHERE o.status IN ('PAID', 'SHIPPED', 'DELIVERED')")
	BigDecimal sumTotalSales();

	@Query("SELECT COUNT(o) FROM OrderEntity o WHERE o.status = 'PENDING'")
	long countPendingOrders();

	@org.springframework.data.jpa.repository.EntityGraph(attributePaths = {"items", "items.product", "items.variant",
		"items.variant.media", "user"})
	@org.springframework.data.jpa.repository.Query("SELECT COUNT(o) FROM OrderEntity o WHERE o.status <> :status")
	long countByStatusNot(@org.springframework.data.repository.query.Param("status") OrderStatus status);

	@org.springframework.data.jpa.repository.EntityGraph(attributePaths = {"items", "items.product", "items.variant",
			"items.variant.media", "user"})
	java.util.List<OrderEntity> findDistinctByCreatedAtAfter(OffsetDateTime date);

	@org.springframework.data.jpa.repository.EntityGraph(attributePaths = {"items", "items.product", "items.variant",
			"items.variant.media", "user"})
	java.util.Optional<OrderEntity> findByOrderNumberAndSource(String orderNumber, String source);

    @Query("SELECT COUNT(o) > 0 FROM OrderEntity o JOIN o.items i WHERE o.user.id = :userId AND o.status = :status AND i.product.id = :productId")
    boolean existsByUserIdAndStatusAndProductId(UUID userId, OrderStatus status, UUID productId);

	@org.springframework.data.jpa.repository.EntityGraph(attributePaths = {"items", "items.product", "items.variant",
			"items.variant.media", "user"})
	@org.springframework.data.jpa.repository.Query("SELECT DISTINCT o FROM OrderEntity o WHERE o.user.id = :userId ORDER BY o.createdAt DESC")
	java.util.List<OrderEntity> findDistinctByUserIdOrderByCreatedAtDesc(@org.springframework.data.repository.query.Param("userId") UUID userId);

	@org.springframework.data.jpa.repository.EntityGraph(attributePaths = {"items", "items.product", "items.variant",
			"user"})
	@Query("SELECT DISTINCT o FROM OrderEntity o WHERE o.documentExpiryDate <= :currentDateTime")
	java.util.List<OrderEntity> findOrdersWithExpiredDocuments(OffsetDateTime currentDateTime);

	// --- Analytics Queries ---

    @Query("SELECT COUNT(DISTINCT o.user.id) FROM OrderEntity o WHERE o.status IN ('PAID', 'SHIPPED', 'DELIVERED')")
    long countDistinctCustomers();

    @Query("SELECT COUNT(DISTINCT o.user.id) FROM OrderEntity o WHERE o.status IN ('PAID', 'SHIPPED', 'DELIVERED') AND o.user.id IN ("
            + "SELECT o2.user.id FROM OrderEntity o2 WHERE o2.status IN ('PAID', 'SHIPPED', 'DELIVERED') GROUP BY o2.user.id HAVING COUNT(o2) > 1)")
    long countReturningCustomers();

	@Query("SELECT COUNT(o) FROM OrderEntity o WHERE o.status IN ('PAID', 'SHIPPED', 'DELIVERED') AND o.createdAt >= :since")
	long countPaidOrdersAfter(OffsetDateTime since);

	@Query("SELECT COUNT(o) FROM OrderEntity o WHERE o.createdAt >= :since")
	long countAllOrdersAfter(OffsetDateTime since);

	@org.springframework.data.jpa.repository.EntityGraph(attributePaths = {"items", "items.product", "items.variant",
			"items.variant.media", "user"})
	@org.springframework.data.jpa.repository.Query("SELECT o FROM OrderEntity o WHERE o.user.id = :userId")
	java.util.List<OrderEntity> findByUserId(@org.springframework.data.repository.query.Param("userId") UUID userId);

	@org.springframework.data.jpa.repository.EntityGraph(attributePaths = {"items", "items.product", "items.variant",
			"items.variant.media", "user"})
	@org.springframework.data.jpa.repository.Query("SELECT o FROM OrderEntity o WHERE o.user.id = :userId")
	org.springframework.data.domain.Page<OrderEntity> findByUserId(@org.springframework.data.repository.query.Param("userId") UUID userId,
			org.springframework.data.domain.Pageable pageable);

	@org.springframework.data.jpa.repository.EntityGraph(attributePaths = {"items", "items.product", "items.variant",
			"items.variant.media", "user"})
	@Query("SELECT DISTINCT o FROM OrderEntity o WHERE o.user.email = :email ORDER BY o.createdAt DESC")
	java.util.List<OrderEntity> findDistinctByUserEmailOrderByCreatedAtDesc(String email);

	@org.springframework.data.jpa.repository.EntityGraph(attributePaths = {"items", "items.product", "items.variant",
			"items.variant.media", "user"})
	java.util.Optional<OrderEntity> findByShippingIdExternal(String shippingIdExternal);

	@org.springframework.data.jpa.repository.EntityGraph(attributePaths = {"items", "items.product", "items.variant",
			"items.variant.media", "user"})
	java.util.Optional<OrderEntity> findByTrackingCode(String trackingCode);

	@org.springframework.data.jpa.repository.EntityGraph(attributePaths = {"items", "items.product", "items.variant",
			"items.variant.media", "user"})
	@Query("SELECT DISTINCT o FROM OrderEntity o WHERE o.user.name LIKE %:name% ORDER BY o.createdAt DESC")
	java.util.List<OrderEntity> findDistinctByUserNameContainingOrderByCreatedAtDesc(String name);

	@Query("SELECT SUM(o.totalAmount) FROM OrderEntity o WHERE o.id IN (SELECT cc.orderId FROM AffiliateCommissionEntity cc WHERE cc.affiliateId = :affiliateId)")
	BigDecimal sumProductSubtotalByAffiliate(UUID affiliateId);

    @Query("SELECT COUNT(o) FROM OrderEntity o WHERE o.id IN (SELECT cc.orderId FROM AffiliateCommissionEntity cc WHERE cc.affiliateId = :affiliateId)")
    Integer countOrdersByAffiliate(UUID affiliateId);

	/**
	 * Links guest orders (no account, matched by checkout e-mail) to an account.
	 * Only orders with user_id NULL are touched; the e-mail match is
	 * case-insensitive. Used at account verification to rescue the purchase
	 * history made as a visitor.
	 *
	 * @param email      verified account e-mail
	 * @param userEntity reference of the account to link
	 * @return number of orders linked
	 */
	@Modifying
	@Transactional
	@Query("UPDATE OrderEntity o SET o.user = :userEntity WHERE o.user IS NULL AND LOWER(o.customerEmail) = LOWER(:email)")
	int linkGuestOrdersByEmail(@org.springframework.data.repository.query.Param("email") String email,
			@org.springframework.data.repository.query.Param("userEntity") com.atelie.ecommerce.infrastructure.persistence.auth.entity.UserEntity userEntity);

	/**
	 * Lista data e valor dos pedidos pagos no intervalo informado.
	 *
	 * <p>
	 * Usado pelo controle financeiro para somar o VGV do site. O status
	 * {@code OUT_FOR_DELIVERY} entra na conta porque o pedido já foi pago, mesmo
	 * antes da entrega. O corte usa {@code createdAt}, pois o projeto ainda não
	 * guarda a data efetiva de pagamento.
	 * </p>
	 *
	 * @param start início do intervalo (inclusivo)
	 * @param end   fim do intervalo (exclusivo)
	 * @return pares data/valor dos pedidos pagos
	 */
	@Query("""
			SELECT o.createdAt, o.totalAmount FROM OrderEntity o
			WHERE o.status IN ('PAID', 'SHIPPED', 'OUT_FOR_DELIVERY', 'DELIVERED')
			AND o.createdAt >= :rangeStart AND o.createdAt < :rangeEnd
			ORDER BY o.createdAt
			""")
	java.util.List<Object[]> findPaidSalesBetween(
			@org.springframework.data.repository.query.Param("rangeStart") OffsetDateTime rangeStart,
			@org.springframework.data.repository.query.Param("rangeEnd") OffsetDateTime rangeEnd);

	/**
	 * Itens dos pedidos pagos no intervalo, com dados do pedido, para o lucro
	 * real do Financeiro (pedido, criação, total dos itens, desconto, variante e
	 * quantidade).
	 *
	 * @param rangeStart início do intervalo (inclusivo)
	 * @param rangeEnd   fim do intervalo (exclusivo)
	 * @return linhas pedido/item
	 */
	@Query("""
			SELECT o.id, o.createdAt, o.totalAmount, o.discount, variant.id, item.quantity
			FROM OrderItemEntity item JOIN item.order o LEFT JOIN item.variant variant
			WHERE o.status IN ('PAID', 'SHIPPED', 'OUT_FOR_DELIVERY', 'DELIVERED')
			AND o.createdAt >= :rangeStart AND o.createdAt < :rangeEnd
			ORDER BY o.createdAt
			""")
	java.util.List<Object[]> findPaidOrderItemsBetween(
			@org.springframework.data.repository.query.Param("rangeStart") OffsetDateTime rangeStart,
			@org.springframework.data.repository.query.Param("rangeEnd") OffsetDateTime rangeEnd);
}
