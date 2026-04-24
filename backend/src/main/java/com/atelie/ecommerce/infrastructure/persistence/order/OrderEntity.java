package com.atelie.ecommerce.infrastructure.persistence.order;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.UUID;

import lombok.*;

import jakarta.persistence.*;

@Entity
@Table(name = "orders", indexes = {@Index(name = "idx_orders_user", columnList = "user_id"),
  @Index(name = "idx_orders_status", columnList = "status"),
  @Index(name = "idx_orders_order_number", columnList = "order_number"),
  @Index(name = "idx_orders_created", columnList = "created_at")})
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class OrderEntity {

	@Id
	@Column(name = "id")
	private UUID id;

	@Column(name = "customer_name")
	private String customerName;

	@Column(name = "customer_email")
	private String customerEmail;

	@Column(name = "customer_phone")
	private String customerPhone;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "user_id")
	private com.atelie.ecommerce.infrastructure.persistence.auth.entity.UserEntity user;

	@Enumerated(EnumType.STRING)
	private com.atelie.ecommerce.domain.order.model.OrderStatus status;

	@Column(name = "total_amount")
	private BigDecimal totalAmount;

	@Column(name = "payment_method")
	private String paymentMethod;

	private BigDecimal discount;

	// Campos exigidos pelo código legado
	private String source; // Ex: "SITE", "MERCADO_LIVRE"

@Column(name = "order_number")
private String orderNumber;

	@Column(name = "utm_source")
	private String utmSource;

	@Column(name = "utm_medium")
	private String utmMedium;

	@Column(name = "utm_campaign")
	private String utmCampaign;

	@OneToMany(mappedBy = "order", cascade = CascadeType.ALL, orphanRemoval = true)
	@org.hibernate.annotations.BatchSize(size = 20)
	@Builder.Default
	private Set<OrderItemEntity> items = new LinkedHashSet<>();

	@Column(name = "created_at")
	private OffsetDateTime createdAt;

	@Column(name = "updated_at")
	private OffsetDateTime updatedAt;

	@Column(name = "shipping_street")
	private String shippingStreet;

	@Column(name = "shipping_number")
	private String shippingNumber;

	@Column(name = "shipping_complement")
	private String shippingComplement;

	@Column(name = "shipping_neighborhood")
	private String shippingNeighborhood;

	@Column(name = "shipping_city")
	private String shippingCity;

	@Column(name = "shipping_state", length = 2)
	private String shippingState;

	@Column(name = "shipping_zip_code", length = 10)
	private String shippingZipCode;

	@Column(name = "shipping_cost")
	private BigDecimal shippingCost;

	@Column(name = "shipping_provider")
	private String shippingProvider;

	@Column(name = "shipping_service_id")
	private String shippingServiceId;

	@Column(name = "label_url_me")
	private String labelUrlMe;

	@Column(name = "label_url_custom")
	private String labelUrlCustom;

	@Column(name = "invoice_url")
	private String invoiceUrl;

	@Column(name = "tracking_code", length = 100)
	private String trackingCode;

	@Column(name = "shipping_id_external")
	private String shippingIdExternal;

	@Column(name = "document_expiry_date")
	private OffsetDateTime documentExpiryDate;

	@Column(name = "cancel_reason", length = 500)
	private String cancelReason;

@Column(name = "payment_external_id")
private String paymentExternalId; // Manter para pagamento (não renomear)

	@Column(name = "refund_id")
	private String refundId;

	@Column(name = "reverse_tracking_code")
	private String reverseTrackingCode;

	@Column(name = "customer_document")
	private String customerDocument;

	private Integer installments;

	@Column(name = "coupon_code")
	private String couponCode;

	public void setItems(Set<OrderItemEntity> items) {
		this.items = items;
		if (items != null) {
			items.forEach(item -> item.setOrder(this));
		}
	}

public void addItem(OrderItemEntity item) {
    items.add(item);
    item.setOrder(this);
  }

  public String getOrderNumber() {
    return orderNumber;
  }

  public void setOrderNumber(String orderNumber) {
    this.orderNumber = orderNumber;
  }

	@PrePersist
	protected void onCreate() {
		ZoneId zone = ZoneId.of("America/Sao_Paulo");
		if (id == null) {
			id = UUID.randomUUID();
		}
		if (createdAt == null)
			createdAt = OffsetDateTime.now(zone);
		updatedAt = OffsetDateTime.now(zone);
	}

	@PreUpdate
	protected void onUpdate() {
		updatedAt = OffsetDateTime.now(ZoneId.of("America/Sao_Paulo"));
	}
}
