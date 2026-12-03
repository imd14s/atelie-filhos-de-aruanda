package com.atelie.ecommerce.infrastructure.persistence.order;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

import lombok.RequiredArgsConstructor;

import jakarta.persistence.EntityManager;

import org.springframework.stereotype.Component;

import com.atelie.ecommerce.domain.order.model.Order;
import com.atelie.ecommerce.domain.order.model.OrderItem;
import com.atelie.ecommerce.domain.order.repository.OrderRepository;

@Component
@RequiredArgsConstructor
@org.springframework.transaction.annotation.Transactional(readOnly = true)
public class JpaOrderRepositoryAdapter implements OrderRepository {

	private final JpaOrderRepository jpaRepository;
	private final EntityManager entityManager;

	@Override
	public Optional<Order> findById(String orderId) {
		return jpaRepository.findById(UUID.fromString(orderId)).map(entity -> toDomain(entity));
	}

	@Override
	public Optional<Order> findByIdWithDetails(String orderId) {
		return jpaRepository.findByIdWithItems(UUID.fromString(orderId)).map(entity -> toDomain(entity));
	}

@Override
public Optional<Order> findByOrderNumberAndSource(String orderNumber, String source) {
return jpaRepository.findByOrderNumberAndSource(orderNumber, source).map(entity -> toDomain(entity));
}

	@Override
	public List<Order> findByUserId(String userId) {
		return jpaRepository.findDistinctByUserIdOrderByCreatedAtDesc(UUID.fromString(userId)).stream()
				.map(entity -> toDomain(entity)).collect(Collectors.toList());
	}

	@Override
	public org.springframework.data.domain.Page<Order> findByUserId(String userId,
			org.springframework.data.domain.Pageable pageable) {
		return jpaRepository.findByUserId(UUID.fromString(userId), pageable).map(entity -> toDomain(entity));
	}

	@Override
	public List<Order> findAll() {
		return jpaRepository.findAll().stream().map(entity -> toDomain(entity)).collect(Collectors.toList());
	}

	@Override
	public org.springframework.data.domain.Page<Order> findAll(org.springframework.data.domain.Pageable pageable) {
		return jpaRepository.findAll(pageable).map(entity -> toDomain(entity));
	}

	@Override
	public java.math.BigDecimal sumTotalSales() {
		return jpaRepository.sumTotalSales();
	}

	@Override
	public Long countPendingOrders() {
		return jpaRepository.countPendingOrders();
	}

	@Override
	public List<Order> findByCreatedAtAfter(OffsetDateTime date) {
		return jpaRepository.findDistinctByCreatedAtAfter(date).stream().map(entity -> toDomain(entity))
				.collect(Collectors.toList());
	}

	@Override
	public List<Order> findOrdersWithExpiredDocuments(OffsetDateTime currentDateTime) {
		return jpaRepository.findOrdersWithExpiredDocuments(currentDateTime).stream().map(entity -> toDomain(entity))
				.collect(Collectors.toList());
	}

	@Override
	public Optional<Order> findByShippingIdExternal(String shippingIdExternal) {
		return jpaRepository.findByShippingIdExternal(shippingIdExternal).map(entity -> toDomain(entity));
	}

	@Override
	public Optional<Order> findByTrackingCode(String trackingCode) {
		return jpaRepository.findByTrackingCode(trackingCode).map(entity -> toDomain(entity));
	}

	@Override
	public List<Order> findByUserIdOrderByCreatedAtDesc(String userId) {
		return jpaRepository.findDistinctByUserIdOrderByCreatedAtDesc(UUID.fromString(userId)).stream()
				.map(entity -> toDomain(entity)).collect(Collectors.toList());
	}

	@Override
	public Order save(Order order) {
		OrderEntity entity = toEntity(order);
		OrderEntity saved = jpaRepository.save(entity);
		return toDomain(saved);
	}

	@Override
	public void deleteAll() {
		jpaRepository.deleteAll();
	}

	/**
	 * Links guest orders made with the given e-mail to the account, so the
	 * purchase history made as a visitor shows up in the account. Only orders
	 * without an account (user_id NULL) are affected.
	 *
	 * @param email  verified account e-mail
	 * @param userId id of the account
	 * @return number of orders linked
	 */
	@Override
	@org.springframework.transaction.annotation.Transactional
	public int linkGuestOrdersByEmail(String email, String userId) {
		if (email == null || email.isBlank() || userId == null) {
			return 0;
		}
		com.atelie.ecommerce.infrastructure.persistence.auth.entity.UserEntity userRef = entityManager.getReference(
				com.atelie.ecommerce.infrastructure.persistence.auth.entity.UserEntity.class,
				UUID.fromString(userId));
		return jpaRepository.linkGuestOrdersByEmail(email.trim(), userRef);
	}

	@Override
	public java.math.BigDecimal sumProductSubtotalByAffiliate(java.util.UUID affiliateId) {
		return jpaRepository.sumProductSubtotalByAffiliate(affiliateId);
	}

	@Override
	public Integer countOrdersByAffiliate(java.util.UUID affiliateId) {
		return jpaRepository.countOrdersByAffiliate(affiliateId);
	}

	private OrderEntity toEntity(Order order) {
		OrderEntity entity = new OrderEntity();
		if (order.getId() != null) {
			entity.setId(UUID.fromString(order.getId()));
		} else {
			entity.setId(UUID.randomUUID());
		}

		if (order.getUserId() != null) {
			try {
				UUID userUuid = UUID.fromString(order.getUserId());
				var userRef = entityManager.getReference(
						com.atelie.ecommerce.infrastructure.persistence.auth.entity.UserEntity.class, userUuid);
				entity.setUser(userRef);
			} catch (Exception exception) {
				// Se o UUID for inválido ou usuário não existir, ignoramos a associação
				// silenciosamente
				// ou poderíamos logar um aviso.
			}
		}

		entity.setCustomerName(order.getCustomerName());
		entity.setCustomerEmail(order.getCustomerEmail());
		entity.setCustomerPhone(order.getCustomerPhone());
		entity.setStatus(order.getStatus());
		entity.setTotalAmount(order.getTotalAmount());
		entity.setPaidAmount(order.getPaidAmount());
		entity.setDiscount(order.getDiscount());
		entity.setPaymentMethod(order.getPaymentMethod());
entity.setSource(order.getSource());
entity.setOrderNumber(order.getOrderNumber());
entity.setUtmSource(order.getUtmSource());
		entity.setUtmMedium(order.getUtmMedium());
		entity.setUtmCampaign(order.getUtmCampaign());
		entity.setCreatedAt(order.getCreatedAt());
		entity.setUpdatedAt(order.getUpdatedAt());

		entity.setShippingStreet(order.getShippingStreet());
		entity.setShippingNumber(order.getShippingNumber());
		entity.setShippingComplement(order.getShippingComplement());
		entity.setShippingNeighborhood(order.getShippingNeighborhood());
		entity.setShippingCity(order.getShippingCity());
		entity.setShippingState(order.getShippingState());
		entity.setShippingZipCode(order.getShippingZipCode());
		entity.setShippingCost(order.getShippingCost());
		entity.setShippingProvider(order.getShippingProvider());
		entity.setShippingServiceName(order.getShippingServiceName());
		entity.setTrackingCode(order.getTrackingCode());
		entity.setShippingIdExternal(order.getShippingIdExternal());
		entity.setReverseTrackingCode(order.getReverseTrackingCode());
		entity.setCustomerDocument(order.getCustomerDocument());
		entity.setInstallments(order.getInstallments());
		entity.setCouponCode(order.getCouponCode());

		entity.setCancelReason(order.getCancelReason());
		entity.setRefundId(order.getRefundId());
		entity.setInvoiceUrl(order.getInvoiceUrl());
		entity.setLabelUrlMe(order.getLabelUrlMe());
		entity.setLabelUrlCustom(order.getLabelUrlCustom());
		entity.setDocumentExpiryDate(order.getDocumentExpiryDate());
		entity.setPaymentExternalId(order.getPaymentIdExternal());

		if (order.getItems() != null) {
			order.getItems().forEach(item -> entity.addItem(itemToEntity(item, entity)));
		}

		return entity;
	}

	private OrderItemEntity itemToEntity(OrderItem item, OrderEntity order) {
		OrderItemEntity entity = new OrderItemEntity();
		if (item.getId() != null) {
			entity.setId(UUID.fromString(item.getId()));
		} else {
			entity.setId(UUID.randomUUID());
		}
		entity.setOrder(order);
		entity.setProductName(item.getProductName());
		entity.setSku(item.getSku());
		entity.setProductImageUrl(item.getProductImage());
		entity.setQuantity(item.getQuantity());
		entity.setUnitPrice(item.getPrice());
		entity.setDiscount(item.getDiscount());

		// Calcular total_price para evitar Not Null constraint violation
		if (item.getPrice() != null && item.getQuantity() != null) {
			entity.setTotalPrice(item.getPrice().multiply(new java.math.BigDecimal(item.getQuantity())));
		}

		if (item.getProductId() != null) {
			try {
				entity.setProduct(entityManager.getReference(
						com.atelie.ecommerce.infrastructure.persistence.product.entity.ProductEntity.class,
						UUID.fromString(item.getProductId())));
			} catch (Exception exception) {
				// Ignore missing product ref for consistency with other parts
			}
		}
		if (item.getVariantId() != null) {
			try {
				entity.setVariant(entityManager.getReference(
						com.atelie.ecommerce.infrastructure.persistence.product.ProductVariantEntity.class,
						UUID.fromString(item.getVariantId())));
		} catch (Exception exception) {
			// Ignore missing variant ref
			}
		}

		entity.setColor(item.getColor());
		entity.setSize(item.getSize());

		return entity;
	}

	private Order toDomain(OrderEntity entity) {
		return Order.builder().id(entity.getId().toString())
				.userId(entity.getUser() != null ? entity.getUser().getId().toString() : null)
				.customerName(entity.getCustomerName()).customerEmail(entity.getCustomerEmail())
				.customerPhone(entity.getCustomerPhone()).status(entity.getStatus())
				.totalAmount(entity.getTotalAmount()).discount(entity.getDiscount())
				.paymentMethod(entity.getPaymentMethod()).source(entity.getSource()).orderNumber(entity.getOrderNumber())
				.utmSource(entity.getUtmSource()).utmMedium(entity.getUtmMedium()).utmCampaign(entity.getUtmCampaign())
				.createdAt(entity.getCreatedAt()).updatedAt(entity.getUpdatedAt())
				.shippingStreet(entity.getShippingStreet()).shippingNumber(entity.getShippingNumber())
				.shippingComplement(entity.getShippingComplement())
				.shippingNeighborhood(entity.getShippingNeighborhood()).shippingCity(entity.getShippingCity())
				.shippingState(entity.getShippingState()).shippingZipCode(entity.getShippingZipCode())
				.shippingCost(entity.getShippingCost()).shippingProvider(entity.getShippingProvider())
				.shippingServiceId(entity.getShippingServiceId()).shippingServiceName(entity.getShippingServiceName()).trackingCode(entity.getTrackingCode())
				.shippingIdExternal(entity.getShippingIdExternal()).reverseTrackingCode(entity.getReverseTrackingCode())
				.cancelReason(entity.getCancelReason()).refundId(entity.getRefundId())
				.invoiceUrl(entity.getInvoiceUrl()).labelUrlMe(entity.getLabelUrlMe())
				.labelUrlCustom(entity.getLabelUrlCustom()).documentExpiryDate(entity.getDocumentExpiryDate())
				.customerDocument(entity.getCustomerDocument()).paymentIdExternal(entity.getPaymentExternalId())
				.paidAmount(entity.getPaidAmount())
				.installments(entity.getInstallments()).couponCode(entity.getCouponCode())
				.items(entity.getItems().stream().map(itemEntity -> itemToDomain(itemEntity)).collect(Collectors.toList())).build();
	}

	private OrderItem itemToDomain(OrderItemEntity entity) {
		// Priorizar dados persistidos na própria tabela para garantir auto-suficiência
		String name = entity.getProductName() != null
				? entity.getProductName()
				: (entity.getProduct() != null ? entity.getProduct().getTitle() : "Unknown");
		String itemSku = entity.getSku() != null
				? entity.getSku()
				: (entity.getVariant() != null ? entity.getVariant().getSku() : null);
		String image = entity.getProductImageUrl();

		if (image == null) {
			// Fallback para pedidos legados sem imagem persistida
			if (entity.getVariant() != null) {
				if (entity.getVariant().getImages() != null && !entity.getVariant().getImages().isEmpty()) {
					image = entity.getVariant().getImages().stream().findFirst().orElse(null);
				} else if (entity.getVariant().getImageUrl() != null) {
					image = entity.getVariant().getImageUrl();
				}
			}
			if (image == null && entity.getProduct() != null) {
				image = entity.getProduct().getMainImage();
			}
		}

		return OrderItem.builder().id(entity.getId().toString())
				.productId(entity.getProduct() != null ? entity.getProduct().getId().toString() : null)
				.variantId(entity.getVariant() != null ? entity.getVariant().getId().toString() : null)
				.slug(entity.getVariant() != null ? entity.getVariant().getSlug() : null)
				.productName(name).productImage(image).sku(itemSku)
			.color(entity.getColor() != null ? entity.getColor() : (entity.getVariant() != null ? entity.getVariant().getColor() : null))
			.size(entity.getSize() != null ? entity.getSize() : (entity.getVariant() != null ? entity.getVariant().getSize() : null))
			.quantity(entity.getQuantity())
				.price(entity.getUnitPrice()).discount(entity.getDiscount()).build();
	}
}
