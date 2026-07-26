package com.atelie.ecommerce.infrastructure.persistence.order;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.UUID;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

import com.atelie.ecommerce.domain.order.model.OrderStatus;
import com.atelie.ecommerce.infrastructure.persistence.auth.entity.UserEntity;

@Entity
@Table(name = "orders", indexes = { @Index(name = "idx_orders_user", columnList = "user_id"),
		@Index(name = "idx_orders_status", columnList = "status"),
		@Index(name = "idx_orders_order_number", columnList = "order_number"),
		@Index(name = "idx_orders_created", columnList = "created_at") })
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
	private UserEntity user;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false)
	private OrderStatus status;

	@Column(name = "total_amount", nullable = false)
	private BigDecimal totalAmount;

	/**
	 * Amount actually charged by the payment provider (filled from the webhook
	 * payload). May differ from finalTotal in edge cases (provider-side fees,
	 * unrecognized discounts) — refunds should target paidAmount, not the
	 * locally calculated total.
	 */
	@Column(name = "paid_amount")
	private BigDecimal paidAmount;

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

	@Column(name = "shipping_service_name")
	private String shippingServiceName;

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

	@Column(name = "estimated_delivery_date")
	private OffsetDateTime estimatedDeliveryDate;

	public OrderEntity() {
	}

	public OrderEntity(UUID id, String customerName, String customerEmail, String customerPhone, UserEntity user,
			OrderStatus status, BigDecimal totalAmount, String paymentMethod, BigDecimal discount, String source,
			String orderNumber, String utmSource, String utmMedium, String utmCampaign, Set<OrderItemEntity> items,
			OffsetDateTime createdAt, OffsetDateTime updatedAt, String shippingStreet, String shippingNumber,
			String shippingComplement, String shippingNeighborhood, String shippingCity, String shippingState,
			String shippingZipCode, BigDecimal shippingCost, String shippingProvider, String shippingServiceId,
			String shippingServiceName,
			String labelUrlMe, String labelUrlCustom, String invoiceUrl, String trackingCode, String shippingIdExternal,
			OffsetDateTime documentExpiryDate, String cancelReason, String paymentExternalId, String refundId,
			String reverseTrackingCode, String customerDocument, Integer installments, String couponCode,
			OffsetDateTime estimatedDeliveryDate) {
		this.id = id;
		this.customerName = customerName;
		this.customerEmail = customerEmail;
		this.customerPhone = customerPhone;
		this.user = user;
		this.status = status;
		this.totalAmount = totalAmount;
		this.paymentMethod = paymentMethod;
		this.discount = discount;
		this.source = source;
		this.orderNumber = orderNumber;
		this.utmSource = utmSource;
		this.utmMedium = utmMedium;
		this.utmCampaign = utmCampaign;
		this.setItems(items);
		this.createdAt = createdAt;
		this.updatedAt = updatedAt;
		this.shippingStreet = shippingStreet;
		this.shippingNumber = shippingNumber;
		this.shippingComplement = shippingComplement;
		this.shippingNeighborhood = shippingNeighborhood;
		this.shippingCity = shippingCity;
		this.shippingState = shippingState;
		this.shippingZipCode = shippingZipCode;
		this.shippingCost = shippingCost;
		this.shippingProvider = shippingProvider;
		this.shippingServiceId = shippingServiceId;
		this.shippingServiceName = shippingServiceName;
		this.labelUrlMe = labelUrlMe;
		this.labelUrlCustom = labelUrlCustom;
		this.invoiceUrl = invoiceUrl;
		this.trackingCode = trackingCode;
		this.shippingIdExternal = shippingIdExternal;
		this.documentExpiryDate = documentExpiryDate;
		this.cancelReason = cancelReason;
		this.paymentExternalId = paymentExternalId;
		this.refundId = refundId;
		this.reverseTrackingCode = reverseTrackingCode;
		this.customerDocument = customerDocument;
		this.installments = installments;
		this.couponCode = couponCode;
		this.estimatedDeliveryDate = estimatedDeliveryDate;
	}

	public UUID getId() {
		return id;
	}

	public void setId(UUID id) {
		this.id = id;
	}

	public String getCustomerName() {
		return customerName;
	}

	public void setCustomerName(String customerName) {
		this.customerName = customerName;
	}

	public String getCustomerEmail() {
		return customerEmail;
	}

	public void setCustomerEmail(String customerEmail) {
		this.customerEmail = customerEmail;
	}

	public String getCustomerPhone() {
		return customerPhone;
	}

	public void setCustomerPhone(String customerPhone) {
		this.customerPhone = customerPhone;
	}

	public UserEntity getUser() {
		return user;
	}

	public void setUser(UserEntity user) {
		this.user = user;
	}

	public OrderStatus getStatus() {
		return status;
	}

	public void setStatus(OrderStatus status) {
		this.status = status;
	}

	public BigDecimal getTotalAmount() {
		return totalAmount;
	}

	public void setTotalAmount(BigDecimal totalAmount) {
		this.totalAmount = totalAmount;
	}

	public BigDecimal getPaidAmount() {
		return paidAmount;
	}

	public void setPaidAmount(BigDecimal paidAmount) {
		this.paidAmount = paidAmount;
	}

	public String getPaymentMethod() {
		return paymentMethod;
	}

	public void setPaymentMethod(String paymentMethod) {
		this.paymentMethod = paymentMethod;
	}

	public BigDecimal getDiscount() {
		return discount;
	}

	public void setDiscount(BigDecimal discount) {
		this.discount = discount;
	}

	public String getSource() {
		return source;
	}

	public void setSource(String source) {
		this.source = source;
	}

	public String getOrderNumber() {
		return orderNumber;
	}

	public void setOrderNumber(String orderNumber) {
		this.orderNumber = orderNumber;
	}

	public String getUtmSource() {
		return utmSource;
	}

	public void setUtmSource(String utmSource) {
		this.utmSource = utmSource;
	}

	public String getUtmMedium() {
		return utmMedium;
	}

	public void setUtmMedium(String utmMedium) {
		this.utmMedium = utmMedium;
	}

	public String getUtmCampaign() {
		return utmCampaign;
	}

	public void setUtmCampaign(String utmCampaign) {
		this.utmCampaign = utmCampaign;
	}

	public Set<OrderItemEntity> getItems() {
		return items;
	}

	public void setItems(Set<OrderItemEntity> items) {
		this.items = items != null ? items : new LinkedHashSet<>();
		if (items != null) {
			items.forEach(item -> item.setOrder(this));
		}
	}

	public void addItem(OrderItemEntity item) {
		if (items == null) {
			items = new LinkedHashSet<>();
		}
		items.add(item);
		item.setOrder(this);
	}

	public OffsetDateTime getCreatedAt() {
		return createdAt;
	}

	public void setCreatedAt(OffsetDateTime createdAt) {
		this.createdAt = createdAt;
	}

	public OffsetDateTime getUpdatedAt() {
		return updatedAt;
	}

	public void setUpdatedAt(OffsetDateTime updatedAt) {
		this.updatedAt = updatedAt;
	}

	public String getShippingStreet() {
		return shippingStreet;
	}

	public void setShippingStreet(String shippingStreet) {
		this.shippingStreet = shippingStreet;
	}

	public String getShippingNumber() {
		return shippingNumber;
	}

	public void setShippingNumber(String shippingNumber) {
		this.shippingNumber = shippingNumber;
	}

	public String getShippingComplement() {
		return shippingComplement;
	}

	public void setShippingComplement(String shippingComplement) {
		this.shippingComplement = shippingComplement;
	}

	public String getShippingNeighborhood() {
		return shippingNeighborhood;
	}

	public void setShippingNeighborhood(String shippingNeighborhood) {
		this.shippingNeighborhood = shippingNeighborhood;
	}

	public String getShippingCity() {
		return shippingCity;
	}

	public void setShippingCity(String shippingCity) {
		this.shippingCity = shippingCity;
	}

	public String getShippingState() {
		return shippingState;
	}

	public void setShippingState(String shippingState) {
		this.shippingState = shippingState;
	}

	public String getShippingZipCode() {
		return shippingZipCode;
	}

	public void setShippingZipCode(String shippingZipCode) {
		this.shippingZipCode = shippingZipCode;
	}

	public BigDecimal getShippingCost() {
		return shippingCost;
	}

	public void setShippingCost(BigDecimal shippingCost) {
		this.shippingCost = shippingCost;
	}

	public String getShippingProvider() {
		return shippingProvider;
	}

	public void setShippingProvider(String shippingProvider) {
		this.shippingProvider = shippingProvider;
	}

	public String getShippingServiceId() {
		return shippingServiceId;
	}

	public void setShippingServiceId(String shippingServiceId) {
		this.shippingServiceId = shippingServiceId;
	}

	public String getShippingServiceName() {
		return shippingServiceName;
	}

	public void setShippingServiceName(String shippingServiceName) {
		this.shippingServiceName = shippingServiceName;
	}

	public String getLabelUrlMe() {
		return labelUrlMe;
	}

	public void setLabelUrlMe(String labelUrlMe) {
		this.labelUrlMe = labelUrlMe;
	}

	public String getLabelUrlCustom() {
		return labelUrlCustom;
	}

	public void setLabelUrlCustom(String labelUrlCustom) {
		this.labelUrlCustom = labelUrlCustom;
	}

	public String getInvoiceUrl() {
		return invoiceUrl;
	}

	public void setInvoiceUrl(String invoiceUrl) {
		this.invoiceUrl = invoiceUrl;
	}

	public String getTrackingCode() {
		return trackingCode;
	}

	public void setTrackingCode(String trackingCode) {
		this.trackingCode = trackingCode;
	}

	public String getShippingIdExternal() {
		return shippingIdExternal;
	}

	public void setShippingIdExternal(String shippingIdExternal) {
		this.shippingIdExternal = shippingIdExternal;
	}

	public OffsetDateTime getDocumentExpiryDate() {
		return documentExpiryDate;
	}

	public void setDocumentExpiryDate(OffsetDateTime documentExpiryDate) {
		this.documentExpiryDate = documentExpiryDate;
	}

	public String getCancelReason() {
		return cancelReason;
	}

	public void setCancelReason(String cancelReason) {
		this.cancelReason = cancelReason;
	}

	public String getPaymentExternalId() {
		return paymentExternalId;
	}

	public void setPaymentExternalId(String paymentExternalId) {
		this.paymentExternalId = paymentExternalId;
	}

	public String getRefundId() {
		return refundId;
	}

	public void setRefundId(String refundId) {
		this.refundId = refundId;
	}

	public String getReverseTrackingCode() {
		return reverseTrackingCode;
	}

	public void setReverseTrackingCode(String reverseTrackingCode) {
		this.reverseTrackingCode = reverseTrackingCode;
	}

	public String getCustomerDocument() {
		return customerDocument;
	}

	public void setCustomerDocument(String customerDocument) {
		this.customerDocument = customerDocument;
	}

	public Integer getInstallments() {
		return installments;
	}

	public void setInstallments(Integer installments) {
		this.installments = installments;
	}

	public String getCouponCode() {
		return couponCode;
	}

	public void setCouponCode(String couponCode) {
		this.couponCode = couponCode;
	}

	public OffsetDateTime getEstimatedDeliveryDate() {
		return estimatedDeliveryDate;
	}

	public void setEstimatedDeliveryDate(OffsetDateTime estimatedDeliveryDate) {
		this.estimatedDeliveryDate = estimatedDeliveryDate;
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

	public static OrderEntityBuilder builder() {
		return new OrderEntityBuilder();
	}

	public static class OrderEntityBuilder {
		private UUID id;
		private String customerName;
		private String customerEmail;
		private String customerPhone;
		private UserEntity user;
		private OrderStatus status;
		private BigDecimal totalAmount;
		private String paymentMethod;
		private BigDecimal discount;
		private String source;
		private String orderNumber;
		private String utmSource;
		private String utmMedium;
		private String utmCampaign;
		private Set<OrderItemEntity> items = new LinkedHashSet<>();
		private OffsetDateTime createdAt;
		private OffsetDateTime updatedAt;
		private String shippingStreet;
		private String shippingNumber;
		private String shippingComplement;
		private String shippingNeighborhood;
		private String shippingCity;
		private String shippingState;
		private String shippingZipCode;
		private BigDecimal shippingCost;
		private String shippingProvider;
	private String shippingServiceId;
	private String shippingServiceName;
	private String labelUrlMe;
		private String labelUrlCustom;
		private String invoiceUrl;
		private String trackingCode;
		private String shippingIdExternal;
		private OffsetDateTime documentExpiryDate;
		private String cancelReason;
		private String paymentExternalId;
		private String refundId;
		private String reverseTrackingCode;
		private String customerDocument;
		private Integer installments;
		private String couponCode;
		private OffsetDateTime estimatedDeliveryDate;

		public OrderEntityBuilder id(UUID id) {
			this.id = id;
			return this;
		}

		public OrderEntityBuilder customerName(String customerName) {
			this.customerName = customerName;
			return this;
		}

		public OrderEntityBuilder customerEmail(String customerEmail) {
			this.customerEmail = customerEmail;
			return this;
		}

		public OrderEntityBuilder customerPhone(String customerPhone) {
			this.customerPhone = customerPhone;
			return this;
		}

		public OrderEntityBuilder user(UserEntity user) {
			this.user = user;
			return this;
		}

		public OrderEntityBuilder status(OrderStatus status) {
			this.status = status;
			return this;
		}

		public OrderEntityBuilder totalAmount(BigDecimal totalAmount) {
			this.totalAmount = totalAmount;
			return this;
		}

		public OrderEntityBuilder paymentMethod(String paymentMethod) {
			this.paymentMethod = paymentMethod;
			return this;
		}

		public OrderEntityBuilder discount(BigDecimal discount) {
			this.discount = discount;
			return this;
		}

		public OrderEntityBuilder source(String source) {
			this.source = source;
			return this;
		}

		public OrderEntityBuilder orderNumber(String orderNumber) {
			this.orderNumber = orderNumber;
			return this;
		}

		public OrderEntityBuilder utmSource(String utmSource) {
			this.utmSource = utmSource;
			return this;
		}

		public OrderEntityBuilder utmMedium(String utmMedium) {
			this.utmMedium = utmMedium;
			return this;
		}

		public OrderEntityBuilder utmCampaign(String utmCampaign) {
			this.utmCampaign = utmCampaign;
			return this;
		}

		public OrderEntityBuilder items(Set<OrderItemEntity> items) {
			this.items = items;
			return this;
		}

		public OrderEntityBuilder createdAt(OffsetDateTime createdAt) {
			this.createdAt = createdAt;
			return this;
		}

		public OrderEntityBuilder updatedAt(OffsetDateTime updatedAt) {
			this.updatedAt = updatedAt;
			return this;
		}

		public OrderEntityBuilder shippingStreet(String shippingStreet) {
			this.shippingStreet = shippingStreet;
			return this;
		}

		public OrderEntityBuilder shippingNumber(String shippingNumber) {
			this.shippingNumber = shippingNumber;
			return this;
		}

		public OrderEntityBuilder shippingComplement(String shippingComplement) {
			this.shippingComplement = shippingComplement;
			return this;
		}

		public OrderEntityBuilder shippingNeighborhood(String shippingNeighborhood) {
			this.shippingNeighborhood = shippingNeighborhood;
			return this;
		}

		public OrderEntityBuilder shippingCity(String shippingCity) {
			this.shippingCity = shippingCity;
			return this;
		}

		public OrderEntityBuilder shippingState(String shippingState) {
			this.shippingState = shippingState;
			return this;
		}

		public OrderEntityBuilder shippingZipCode(String shippingZipCode) {
			this.shippingZipCode = shippingZipCode;
			return this;
		}

		public OrderEntityBuilder shippingCost(BigDecimal shippingCost) {
			this.shippingCost = shippingCost;
			return this;
		}

		public OrderEntityBuilder shippingProvider(String shippingProvider) {
			this.shippingProvider = shippingProvider;
			return this;
		}

	public OrderEntityBuilder shippingServiceId(String shippingServiceId) {
		this.shippingServiceId = shippingServiceId;
		return this;
	}

	public OrderEntityBuilder shippingServiceName(String shippingServiceName) {
		this.shippingServiceName = shippingServiceName;
		return this;
	}

	public OrderEntityBuilder labelUrlMe(String labelUrlMe) {
			this.labelUrlMe = labelUrlMe;
			return this;
		}

		public OrderEntityBuilder labelUrlCustom(String labelUrlCustom) {
			this.labelUrlCustom = labelUrlCustom;
			return this;
		}

		public OrderEntityBuilder invoiceUrl(String invoiceUrl) {
			this.invoiceUrl = invoiceUrl;
			return this;
		}

		public OrderEntityBuilder trackingCode(String trackingCode) {
			this.trackingCode = trackingCode;
			return this;
		}

		public OrderEntityBuilder shippingIdExternal(String shippingIdExternal) {
			this.shippingIdExternal = shippingIdExternal;
			return this;
		}

		public OrderEntityBuilder documentExpiryDate(OffsetDateTime documentExpiryDate) {
			this.documentExpiryDate = documentExpiryDate;
			return this;
		}

		public OrderEntityBuilder cancelReason(String cancelReason) {
			this.cancelReason = cancelReason;
			return this;
		}

		public OrderEntityBuilder paymentExternalId(String paymentExternalId) {
			this.paymentExternalId = paymentExternalId;
			return this;
		}

		public OrderEntityBuilder refundId(String refundId) {
			this.refundId = refundId;
			return this;
		}

		public OrderEntityBuilder reverseTrackingCode(String reverseTrackingCode) {
			this.reverseTrackingCode = reverseTrackingCode;
			return this;
		}

		public OrderEntityBuilder customerDocument(String customerDocument) {
			this.customerDocument = customerDocument;
			return this;
		}

		public OrderEntityBuilder installments(Integer installments) {
			this.installments = installments;
			return this;
		}

		public OrderEntityBuilder couponCode(String couponCode) {
			this.couponCode = couponCode;
			return this;
		}

		public OrderEntityBuilder estimatedDeliveryDate(OffsetDateTime estimatedDeliveryDate) {
			this.estimatedDeliveryDate = estimatedDeliveryDate;
			return this;
		}

		public OrderEntity build() {
			return new OrderEntity(id, customerName, customerEmail, customerPhone, user, status, totalAmount,
					paymentMethod, discount, source, orderNumber, utmSource, utmMedium, utmCampaign, items, createdAt,
					updatedAt, shippingStreet, shippingNumber, shippingComplement, shippingNeighborhood, shippingCity,
		shippingState, shippingZipCode, shippingCost, shippingProvider, shippingServiceId, shippingServiceName, labelUrlMe,
		labelUrlCustom, invoiceUrl, trackingCode, shippingIdExternal, documentExpiryDate, cancelReason,
					paymentExternalId, refundId, reverseTrackingCode, customerDocument, installments, couponCode,
					estimatedDeliveryDate);
		}
	}
}
