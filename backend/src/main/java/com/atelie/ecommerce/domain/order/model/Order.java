package com.atelie.ecommerce.domain.order.model;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;

public class Order {
	private String id;
	private String userId;
	private String customerName;
	private String customerEmail;
	private String customerPhone;
	private OrderStatus status;
	private BigDecimal totalAmount;
	private BigDecimal discount;
	private String paymentMethod;
	private String couponCode;
private String source;
private String orderNumber;

	// Analytics/UTM
	private String utmSource;
	private String utmMedium;
	private String utmCampaign;

	private List<OrderItem> items;
	private OffsetDateTime createdAt;
	private OffsetDateTime updatedAt;

	// Endereço e entrega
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
	private String trackingCode;
	private String shippingIdExternal;
	private String reverseTrackingCode;
	private String customerDocument;
	private String customerStateRegister;
	private Integer installments;

	// Data estimada de entrega (via cotação de frete)
	private OffsetDateTime estimatedDeliveryDate;

	// Devoluções e Cancelamento
	private String cancelReason;
	private String refundId;
	private String paymentIdExternal;

	/**
	 * Amount actually charged by the payment provider, populated from the
	 * approved webhook. Null until payment confirmation arrives.
	 */
	private BigDecimal paidAmount;

	/** Calcula o valor final real do pedido: Subtotal + Frete - Desconto. */
	public BigDecimal getFinalTotal() {
		BigDecimal subtotal = totalAmount != null ? totalAmount : BigDecimal.ZERO;
		BigDecimal shipping = shippingCost != null ? shippingCost : BigDecimal.ZERO;
		BigDecimal disc = discount != null ? discount : BigDecimal.ZERO;
		return subtotal.add(shipping).subtract(disc);
	}

	// Links de Documentos
	private String invoiceUrl;
	private String labelUrlMe;
	private String labelUrlCustom;
	private OffsetDateTime documentExpiryDate;

    public Order() {}

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId; }
    public String getCustomerName() { return customerName; }
    public void setCustomerName(String customerName) { this.customerName = customerName; }
    public String getCustomerEmail() { return customerEmail; }
    public void setCustomerEmail(String customerEmail) { this.customerEmail = customerEmail; }
    public String getCustomerPhone() { return customerPhone; }
    public void setCustomerPhone(String customerPhone) { this.customerPhone = customerPhone; }
    public OrderStatus getStatus() { return status; }
    public void setStatus(OrderStatus status) { this.status = status; }
    public BigDecimal getTotalAmount() { return totalAmount; }
    public void setTotalAmount(BigDecimal totalAmount) { this.totalAmount = totalAmount; }
    public BigDecimal getDiscount() { return discount; }
    public void setDiscount(BigDecimal discount) { this.discount = discount; }
    public String getPaymentMethod() { return paymentMethod; }
    public void setPaymentMethod(String paymentMethod) { this.paymentMethod = paymentMethod; }
    public String getCouponCode() { return couponCode; }
    public void setCouponCode(String couponCode) { this.couponCode = couponCode; }
    public String getSource() { return source; }
    public void setSource(String source) { this.source = source; }
    public String getOrderNumber() { return orderNumber; }
    public void setOrderNumber(String orderNumber) { this.orderNumber = orderNumber; }
    public String getUtmSource() { return utmSource; }
    public void setUtmSource(String utmSource) { this.utmSource = utmSource; }
    public String getUtmMedium() { return utmMedium; }
    public void setUtmMedium(String utmMedium) { this.utmMedium = utmMedium; }
    public String getUtmCampaign() { return utmCampaign; }
    public void setUtmCampaign(String utmCampaign) { this.utmCampaign = utmCampaign; }
    public List<OrderItem> getItems() { return items; }
    public void setItems(List<OrderItem> items) { this.items = items; }
    public OffsetDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(OffsetDateTime createdAt) { this.createdAt = createdAt; }
    public OffsetDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(OffsetDateTime updatedAt) { this.updatedAt = updatedAt; }
    public String getShippingStreet() { return shippingStreet; }
    public void setShippingStreet(String shippingStreet) { this.shippingStreet = shippingStreet; }
    public String getShippingNumber() { return shippingNumber; }
    public void setShippingNumber(String shippingNumber) { this.shippingNumber = shippingNumber; }
    public String getShippingComplement() { return shippingComplement; }
    public void setShippingComplement(String shippingComplement) { this.shippingComplement = shippingComplement; }
    public String getShippingNeighborhood() { return shippingNeighborhood; }
    public void setShippingNeighborhood(String shippingNeighborhood) { this.shippingNeighborhood = shippingNeighborhood; }
    public String getShippingCity() { return shippingCity; }
    public void setShippingCity(String shippingCity) { this.shippingCity = shippingCity; }
    public String getShippingState() { return shippingState; }
    public void setShippingState(String shippingState) { this.shippingState = shippingState; }
    public String getShippingZipCode() { return shippingZipCode; }
    public void setShippingZipCode(String shippingZipCode) { this.shippingZipCode = shippingZipCode; }
    public BigDecimal getShippingCost() { return shippingCost; }
    public void setShippingCost(BigDecimal shippingCost) { this.shippingCost = shippingCost; }
    public String getShippingProvider() { return shippingProvider; }
    public void setShippingProvider(String shippingProvider) { this.shippingProvider = shippingProvider; }
    public String getShippingServiceId() { return shippingServiceId; }
    public void setShippingServiceId(String shippingServiceId) { this.shippingServiceId = shippingServiceId; }
	/** Returns the human-readable shipping service name (e.g., "PAC", "SEDEX V2"). */
	public String getShippingServiceName() { return shippingServiceName; }
	public void setShippingServiceName(String shippingServiceName) { this.shippingServiceName = shippingServiceName; }
    public String getTrackingCode() { return trackingCode; }
    public void setTrackingCode(String trackingCode) { this.trackingCode = trackingCode; }
    public String getShippingIdExternal() { return shippingIdExternal; }
    public void setShippingIdExternal(String shippingIdExternal) { this.shippingIdExternal = shippingIdExternal; }
    public String getReverseTrackingCode() { return reverseTrackingCode; }
    public void setReverseTrackingCode(String reverseTrackingCode) { this.reverseTrackingCode = reverseTrackingCode; }
    public String getCustomerDocument() { return customerDocument; }
    public void setCustomerDocument(String customerDocument) { this.customerDocument = customerDocument; }
    public String getCustomerStateRegister() { return customerStateRegister; }
    public void setCustomerStateRegister(String customerStateRegister) { this.customerStateRegister = customerStateRegister; }
    public Integer getInstallments() { return installments; }
    public void setInstallments(Integer installments) { this.installments = installments; }
    public OffsetDateTime getEstimatedDeliveryDate() { return estimatedDeliveryDate; }
    public void setEstimatedDeliveryDate(OffsetDateTime estimatedDeliveryDate) { this.estimatedDeliveryDate = estimatedDeliveryDate; }
    public String getCancelReason() { return cancelReason; }
    public void setCancelReason(String cancelReason) { this.cancelReason = cancelReason; }
    public String getRefundId() { return refundId; }
    public void setRefundId(String refundId) { this.refundId = refundId; }
    public String getPaymentIdExternal() { return paymentIdExternal; }
    public void setPaymentIdExternal(String paymentIdExternal) { this.paymentIdExternal = paymentIdExternal; }
    public BigDecimal getPaidAmount() { return paidAmount; }
    public void setPaidAmount(BigDecimal paidAmount) { this.paidAmount = paidAmount; }
    public String getInvoiceUrl() { return invoiceUrl; }
    public void setInvoiceUrl(String invoiceUrl) { this.invoiceUrl = invoiceUrl; }
    public String getLabelUrlMe() { return labelUrlMe; }
    public void setLabelUrlMe(String labelUrlMe) { this.labelUrlMe = labelUrlMe; }
    public String getLabelUrlCustom() { return labelUrlCustom; }
    public void setLabelUrlCustom(String labelUrlCustom) { this.labelUrlCustom = labelUrlCustom; }
    public OffsetDateTime getDocumentExpiryDate() { return documentExpiryDate; }
    public void setDocumentExpiryDate(OffsetDateTime documentExpiryDate) { this.documentExpiryDate = documentExpiryDate; }

    public static OrderBuilder builder() { return new OrderBuilder(); }

    public static class OrderBuilder {
        private String id; private String userId; private String customerName; private String customerEmail; private String customerPhone; private OrderStatus status; private BigDecimal totalAmount; private BigDecimal discount; private String paymentMethod; private String couponCode; private String source; private String orderNumber; private String utmSource; private String utmMedium; private String utmCampaign; private List<OrderItem> items; private OffsetDateTime createdAt; private OffsetDateTime updatedAt; private String shippingStreet; private String shippingNumber; private String shippingComplement; private String shippingNeighborhood; private String shippingCity; private String shippingState; private String shippingZipCode; private BigDecimal shippingCost; private String shippingProvider; private String shippingServiceId; private String shippingServiceName; private String trackingCode; private String shippingIdExternal; private String reverseTrackingCode; private String customerDocument; private String customerStateRegister; private Integer installments; private OffsetDateTime estimatedDeliveryDate; private String cancelReason; private String refundId; private String paymentIdExternal; private BigDecimal paidAmount; private String invoiceUrl; private String labelUrlMe; private String labelUrlCustom; private OffsetDateTime documentExpiryDate;

        public OrderBuilder id(String id) { this.id = id; return this; }
        public OrderBuilder userId(String userId) { this.userId = userId; return this; }
        public OrderBuilder customerName(String customerName) { this.customerName = customerName; return this; }
        public OrderBuilder customerEmail(String customerEmail) { this.customerEmail = customerEmail; return this; }
        public OrderBuilder customerPhone(String customerPhone) { this.customerPhone = customerPhone; return this; }
        public OrderBuilder status(OrderStatus status) { this.status = status; return this; }
        public OrderBuilder totalAmount(BigDecimal totalAmount) { this.totalAmount = totalAmount; return this; }
        public OrderBuilder discount(BigDecimal discount) { this.discount = discount; return this; }
        public OrderBuilder paymentMethod(String paymentMethod) { this.paymentMethod = paymentMethod; return this; }
        public OrderBuilder couponCode(String couponCode) { this.couponCode = couponCode; return this; }
        public OrderBuilder source(String source) { this.source = source; return this; }
        public OrderBuilder orderNumber(String orderNumber) { this.orderNumber = orderNumber; return this; }
        public OrderBuilder utmSource(String utmSource) { this.utmSource = utmSource; return this; }
        public OrderBuilder utmMedium(String utmMedium) { this.utmMedium = utmMedium; return this; }
        public OrderBuilder utmCampaign(String utmCampaign) { this.utmCampaign = utmCampaign; return this; }
        public OrderBuilder items(List<OrderItem> items) { this.items = items; return this; }
        public OrderBuilder createdAt(OffsetDateTime createdAt) { this.createdAt = createdAt; return this; }
        public OrderBuilder updatedAt(OffsetDateTime updatedAt) { this.updatedAt = updatedAt; return this; }
        public OrderBuilder shippingStreet(String shippingStreet) { this.shippingStreet = shippingStreet; return this; }
        public OrderBuilder shippingNumber(String shippingNumber) { this.shippingNumber = shippingNumber; return this; }
        public OrderBuilder shippingComplement(String shippingComplement) { this.shippingComplement = shippingComplement; return this; }
        public OrderBuilder shippingNeighborhood(String shippingNeighborhood) { this.shippingNeighborhood = shippingNeighborhood; return this; }
        public OrderBuilder shippingCity(String shippingCity) { this.shippingCity = shippingCity; return this; }
        public OrderBuilder shippingState(String shippingState) { this.shippingState = shippingState; return this; }
        public OrderBuilder shippingZipCode(String shippingZipCode) { this.shippingZipCode = shippingZipCode; return this; }
        public OrderBuilder shippingCost(BigDecimal shippingCost) { this.shippingCost = shippingCost; return this; }
        public OrderBuilder shippingProvider(String shippingProvider) { this.shippingProvider = shippingProvider; return this; }
        public OrderBuilder shippingServiceId(String shippingServiceId) { this.shippingServiceId = shippingServiceId; return this; }
	/** Sets the human-readable shipping service name. Expects a service name string. Returns this builder. */
	public OrderBuilder shippingServiceName(String shippingServiceName) { this.shippingServiceName = shippingServiceName; return this; }
        public OrderBuilder trackingCode(String trackingCode) { this.trackingCode = trackingCode; return this; }
        public OrderBuilder shippingIdExternal(String shippingIdExternal) { this.shippingIdExternal = shippingIdExternal; return this; }
        public OrderBuilder reverseTrackingCode(String reverseTrackingCode) { this.reverseTrackingCode = reverseTrackingCode; return this; }
        public OrderBuilder customerDocument(String customerDocument) { this.customerDocument = customerDocument; return this; }
        public OrderBuilder customerStateRegister(String customerStateRegister) { this.customerStateRegister = customerStateRegister; return this; }
        public OrderBuilder installments(Integer installments) { this.installments = installments; return this; }
        public OrderBuilder estimatedDeliveryDate(OffsetDateTime estimatedDeliveryDate) { this.estimatedDeliveryDate = estimatedDeliveryDate; return this; }
        public OrderBuilder cancelReason(String cancelReason) { this.cancelReason = cancelReason; return this; }
        public OrderBuilder refundId(String refundId) { this.refundId = refundId; return this; }
        public OrderBuilder paymentIdExternal(String paymentIdExternal) { this.paymentIdExternal = paymentIdExternal; return this; }
        public OrderBuilder paidAmount(BigDecimal paidAmount) { this.paidAmount = paidAmount; return this; }
        public OrderBuilder invoiceUrl(String invoiceUrl) { this.invoiceUrl = invoiceUrl; return this; }
        public OrderBuilder labelUrlMe(String labelUrlMe) { this.labelUrlMe = labelUrlMe; return this; }
        public OrderBuilder labelUrlCustom(String labelUrlCustom) { this.labelUrlCustom = labelUrlCustom; return this; }
        public OrderBuilder documentExpiryDate(OffsetDateTime documentExpiryDate) { this.documentExpiryDate = documentExpiryDate; return this; }

        public Order build() {
            Order order = new Order();
            order.setId(id);
            order.setUserId(userId);
            order.setCustomerName(customerName);
            order.setCustomerEmail(customerEmail);
            order.setCustomerPhone(customerPhone);
            order.setStatus(status);
            order.setTotalAmount(totalAmount);
            order.setDiscount(discount);
            order.setPaymentMethod(paymentMethod);
            order.setCouponCode(couponCode);
            order.setSource(source);
            order.setOrderNumber(orderNumber);
            order.setUtmSource(utmSource);
            order.setUtmMedium(utmMedium);
            order.setUtmCampaign(utmCampaign);
            order.setItems(items);
            order.setCreatedAt(createdAt);
            order.setUpdatedAt(updatedAt);
            order.setShippingStreet(shippingStreet);
            order.setShippingNumber(shippingNumber);
            order.setShippingComplement(shippingComplement);
            order.setShippingNeighborhood(shippingNeighborhood);
            order.setShippingCity(shippingCity);
            order.setShippingState(shippingState);
            order.setShippingZipCode(shippingZipCode);
            order.setShippingCost(shippingCost);
            order.setShippingProvider(shippingProvider);
            order.setShippingServiceId(shippingServiceId);
		order.setShippingServiceName(shippingServiceName);
            order.setTrackingCode(trackingCode);
            order.setShippingIdExternal(shippingIdExternal);
            order.setReverseTrackingCode(reverseTrackingCode);
            order.setCustomerDocument(customerDocument);
            order.setCustomerStateRegister(customerStateRegister);
            order.setInstallments(installments);
            order.setEstimatedDeliveryDate(estimatedDeliveryDate);
            order.setCancelReason(cancelReason);
            order.setRefundId(refundId);
            order.setPaymentIdExternal(paymentIdExternal);
            order.setPaidAmount(paidAmount);
            order.setInvoiceUrl(invoiceUrl);
            order.setLabelUrlMe(labelUrlMe);
            order.setLabelUrlCustom(labelUrlCustom);
            order.setDocumentExpiryDate(documentExpiryDate);
            return order;
        }
    }
}
