package com.atelie.ecommerce.domain.subscription.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

/** Modelo de Domínio Completo para Assinaturas de Clubes (CP-1.5). */
public class Subscription {
    private UUID id;
	private UUID userId;
	private UUID planId;
	private String planName;
	private String status;
	private String frequency;
	private BigDecimal totalPrice;
	private LocalDateTime nextBillingAt;
	private LocalDateTime createdAt;
	private LocalDateTime currentPeriodStart;
	private LocalDateTime currentPeriodEnd;
	private Boolean cancelAtPeriodEnd;
	private LocalDateTime cancelledAt;
	private String paymentStatus;
	private String mercadoPagoSubscriptionId;
	private UUID shippingAddressId;
	private Boolean useDynamicAddress;
	private List<SubscriptionItem> items;
	private SubscriptionShippingConfig shippingConfig;

    public Subscription() {}

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    public UUID getUserId() { return userId; }
    public void setUserId(UUID userId) { this.userId = userId; }
    public UUID getPlanId() { return planId; }
    public void setPlanId(UUID planId) { this.planId = planId; }
    public String getPlanName() { return planName; }
    public void setPlanName(String planName) { this.planName = planName; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public String getFrequency() { return frequency; }
    public void setFrequency(String frequency) { this.frequency = frequency; }
    public BigDecimal getTotalPrice() { return totalPrice; }
    public void setTotalPrice(BigDecimal totalPrice) { this.totalPrice = totalPrice; }
    public LocalDateTime getNextBillingAt() { return nextBillingAt; }
    public void setNextBillingAt(LocalDateTime nextBillingAt) { this.nextBillingAt = nextBillingAt; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public LocalDateTime getCurrentPeriodStart() { return currentPeriodStart; }
    public void setCurrentPeriodStart(LocalDateTime currentPeriodStart) { this.currentPeriodStart = currentPeriodStart; }
    public LocalDateTime getCurrentPeriodEnd() { return currentPeriodEnd; }
    public void setCurrentPeriodEnd(LocalDateTime currentPeriodEnd) { this.currentPeriodEnd = currentPeriodEnd; }
    public Boolean getCancelAtPeriodEnd() { return cancelAtPeriodEnd; }
    public void setCancelAtPeriodEnd(Boolean cancelAtPeriodEnd) { this.cancelAtPeriodEnd = cancelAtPeriodEnd; }
    public LocalDateTime getCancelledAt() { return cancelledAt; }
    public void setCancelledAt(LocalDateTime cancelledAt) { this.cancelledAt = cancelledAt; }
    public String getPaymentStatus() { return paymentStatus; }
    public void setPaymentStatus(String paymentStatus) { this.paymentStatus = paymentStatus; }
    public String getMercadoPagoSubscriptionId() { return mercadoPagoSubscriptionId; }
    public void setMercadoPagoSubscriptionId(String mercadoPagoSubscriptionId) { this.mercadoPagoSubscriptionId = mercadoPagoSubscriptionId; }
    public UUID getShippingAddressId() { return shippingAddressId; }
    public void setShippingAddressId(UUID shippingAddressId) { this.shippingAddressId = shippingAddressId; }
    public Boolean getUseDynamicAddress() { return useDynamicAddress; }
    public void setUseDynamicAddress(Boolean useDynamicAddress) { this.useDynamicAddress = useDynamicAddress; }
    public List<SubscriptionItem> getItems() { return items; }
    public void setItems(List<SubscriptionItem> items) { this.items = items; }
    public SubscriptionShippingConfig getShippingConfig() { return shippingConfig; }
    public void setShippingConfig(SubscriptionShippingConfig shippingConfig) { this.shippingConfig = shippingConfig; }

    public static SubscriptionBuilder builder() { return new SubscriptionBuilder(); }

    public static class SubscriptionBuilder {
        private UUID id; private UUID userId; private UUID planId; private String planName; private String status; private String frequency; private BigDecimal totalPrice; private LocalDateTime nextBillingAt; private LocalDateTime createdAt; private LocalDateTime currentPeriodStart; private LocalDateTime currentPeriodEnd; private Boolean cancelAtPeriodEnd; private LocalDateTime cancelledAt; private String paymentStatus; private String mercadoPagoSubscriptionId; private UUID shippingAddressId; private Boolean useDynamicAddress; private List<SubscriptionItem> items; private SubscriptionShippingConfig shippingConfig;

        public SubscriptionBuilder id(UUID id) { this.id = id; return this; }
        public SubscriptionBuilder userId(UUID userId) { this.userId = userId; return this; }
        public SubscriptionBuilder planId(UUID planId) { this.planId = planId; return this; }
        public SubscriptionBuilder planName(String planName) { this.planName = planName; return this; }
        public SubscriptionBuilder status(String status) { this.status = status; return this; }
        public SubscriptionBuilder frequency(String frequency) { this.frequency = frequency; return this; }
        public SubscriptionBuilder totalPrice(BigDecimal totalPrice) { this.totalPrice = totalPrice; return this; }
        public SubscriptionBuilder nextBillingAt(LocalDateTime nextBillingAt) { this.nextBillingAt = nextBillingAt; return this; }
        public SubscriptionBuilder createdAt(LocalDateTime createdAt) { this.createdAt = createdAt; return this; }
        public SubscriptionBuilder currentPeriodStart(LocalDateTime currentPeriodStart) { this.currentPeriodStart = currentPeriodStart; return this; }
        public SubscriptionBuilder currentPeriodEnd(LocalDateTime currentPeriodEnd) { this.currentPeriodEnd = currentPeriodEnd; return this; }
        public SubscriptionBuilder cancelAtPeriodEnd(Boolean cancelAtPeriodEnd) { this.cancelAtPeriodEnd = cancelAtPeriodEnd; return this; }
        public SubscriptionBuilder cancelledAt(LocalDateTime cancelledAt) { this.cancelledAt = cancelledAt; return this; }
        public SubscriptionBuilder paymentStatus(String paymentStatus) { this.paymentStatus = paymentStatus; return this; }
        public SubscriptionBuilder mercadoPagoSubscriptionId(String mercadoPagoSubscriptionId) { this.mercadoPagoSubscriptionId = mercadoPagoSubscriptionId; return this; }
        public SubscriptionBuilder shippingAddressId(UUID shippingAddressId) { this.shippingAddressId = shippingAddressId; return this; }
        public SubscriptionBuilder useDynamicAddress(Boolean useDynamicAddress) { this.useDynamicAddress = useDynamicAddress; return this; }
        public SubscriptionBuilder items(List<SubscriptionItem> items) { this.items = items; return this; }
        public SubscriptionBuilder shippingConfig(SubscriptionShippingConfig shippingConfig) { this.shippingConfig = shippingConfig; return this; }

        public Subscription build() {
            Subscription subscription = new Subscription();
            subscription.setId(id);
            subscription.setUserId(userId);
            subscription.setPlanId(planId);
            subscription.setPlanName(planName);
            subscription.setStatus(status);
            subscription.setFrequency(frequency);
            subscription.setTotalPrice(totalPrice);
            subscription.setNextBillingAt(nextBillingAt);
            subscription.setCreatedAt(createdAt);
            subscription.setCurrentPeriodStart(currentPeriodStart);
            subscription.setCurrentPeriodEnd(currentPeriodEnd);
            subscription.setCancelAtPeriodEnd(cancelAtPeriodEnd);
            subscription.setCancelledAt(cancelledAt);
            subscription.setPaymentStatus(paymentStatus);
            subscription.setMercadoPagoSubscriptionId(mercadoPagoSubscriptionId);
            subscription.setShippingAddressId(shippingAddressId);
            subscription.setUseDynamicAddress(useDynamicAddress);
            subscription.setItems(items);
            subscription.setShippingConfig(shippingConfig);
            return subscription;
        }
    }

	public static class SubscriptionItem {
		private UUID productId;
		private String productName;
		private int quantity;
		private BigDecimal unitPrice;

        public UUID getProductId() { return productId; }
        public void setProductId(UUID productId) { this.productId = productId; }
        public String getProductName() { return productName; }
        public void setProductName(String productName) { this.productName = productName; }
        public int getQuantity() { return quantity; }
        public void setQuantity(int quantity) { this.quantity = quantity; }
        public BigDecimal getUnitPrice() { return unitPrice; }
        public void setUnitPrice(BigDecimal unitPrice) { this.unitPrice = unitPrice; }

        public SubscriptionItem() {}

        public SubscriptionItem(UUID productId, String productName, int quantity, BigDecimal unitPrice) {
            this.productId = productId; this.productName = productName; this.quantity = quantity; this.unitPrice = unitPrice;
        }

        public static SubscriptionItemBuilder builder() { return new SubscriptionItemBuilder(); }

        public static class SubscriptionItemBuilder {
            private UUID productId; private String productName; private int quantity; private BigDecimal unitPrice;
            public SubscriptionItemBuilder productId(UUID productId) { this.productId = productId; return this; }
            public SubscriptionItemBuilder productName(String productName) { this.productName = productName; return this; }
            public SubscriptionItemBuilder quantity(int quantity) { this.quantity = quantity; return this; }
            public SubscriptionItemBuilder unitPrice(BigDecimal unitPrice) { this.unitPrice = unitPrice; return this; }
            public SubscriptionItem build() {
                return new SubscriptionItem(productId, productName, quantity, unitPrice);
            }
        }
	}

 public static class SubscriptionShippingConfig {
     private UUID id;
        private Boolean adminPaysShipping;
        private BigDecimal shippingCost;
        private Boolean includeInTotal;
        private String shippingProvider;
        private String shippingServiceId;
        private String trackingCode;
        private String labelUrl;
        private Integer estimatedDeliveryDays;

        public UUID getId() { return id; }
        public void setId(UUID id) { this.id = id; }
        public Boolean getAdminPaysShipping() { return adminPaysShipping; }
        public void setAdminPaysShipping(Boolean adminPaysShipping) { this.adminPaysShipping = adminPaysShipping; }
        public BigDecimal getShippingCost() { return shippingCost; }
        public void setShippingCost(BigDecimal shippingCost) { this.shippingCost = shippingCost; }
        public Boolean getIncludeInTotal() { return includeInTotal; }
        public void setIncludeInTotal(Boolean includeInTotal) { this.includeInTotal = includeInTotal; }
        public String getShippingProvider() { return shippingProvider; }
        public void setShippingProvider(String shippingProvider) { this.shippingProvider = shippingProvider; }
        public String getShippingServiceId() { return shippingServiceId; }
        public void setShippingServiceId(String shippingServiceId) { this.shippingServiceId = shippingServiceId; }
        public String getTrackingCode() { return trackingCode; }
        public void setTrackingCode(String trackingCode) { this.trackingCode = trackingCode; }
        public String getLabelUrl() { return labelUrl; }
        public void setLabelUrl(String labelUrl) { this.labelUrl = labelUrl; }
        public Integer getEstimatedDeliveryDays() { return estimatedDeliveryDays; }
        public void setEstimatedDeliveryDays(Integer estimatedDeliveryDays) { this.estimatedDeliveryDays = estimatedDeliveryDays; }

        public SubscriptionShippingConfig() {}

        public SubscriptionShippingConfig(UUID id, Boolean adminPaysShipping, BigDecimal shippingCost, Boolean includeInTotal, String shippingProvider, String shippingServiceId, String trackingCode, String labelUrl, Integer estimatedDeliveryDays) {
            this.id = id; this.adminPaysShipping = adminPaysShipping; this.shippingCost = shippingCost; this.includeInTotal = includeInTotal; this.shippingProvider = shippingProvider; this.shippingServiceId = shippingServiceId; this.trackingCode = trackingCode; this.labelUrl = labelUrl; this.estimatedDeliveryDays = estimatedDeliveryDays;
        }

        public static SubscriptionShippingConfigBuilder builder() { return new SubscriptionShippingConfigBuilder(); }

        public static class SubscriptionShippingConfigBuilder {
            private UUID id; private Boolean adminPaysShipping; private BigDecimal shippingCost; private Boolean includeInTotal; private String shippingProvider; private String shippingServiceId; private String trackingCode; private String labelUrl; private Integer estimatedDeliveryDays;
            public SubscriptionShippingConfigBuilder id(UUID id) { this.id = id; return this; }
            public SubscriptionShippingConfigBuilder adminPaysShipping(Boolean adminPaysShipping) { this.adminPaysShipping = adminPaysShipping; return this; }
            public SubscriptionShippingConfigBuilder shippingCost(BigDecimal shippingCost) { this.shippingCost = shippingCost; return this; }
            public SubscriptionShippingConfigBuilder includeInTotal(Boolean includeInTotal) { this.includeInTotal = includeInTotal; return this; }
            public SubscriptionShippingConfigBuilder shippingProvider(String shippingProvider) { this.shippingProvider = shippingProvider; return this; }
            public SubscriptionShippingConfigBuilder shippingServiceId(String shippingServiceId) { this.shippingServiceId = shippingServiceId; return this; }
            public SubscriptionShippingConfigBuilder trackingCode(String trackingCode) { this.trackingCode = trackingCode; return this; }
            public SubscriptionShippingConfigBuilder labelUrl(String labelUrl) { this.labelUrl = labelUrl; return this; }
            public SubscriptionShippingConfigBuilder estimatedDeliveryDays(Integer estimatedDeliveryDays) { this.estimatedDeliveryDays = estimatedDeliveryDays; return this; }
            public SubscriptionShippingConfig build() {
                return new SubscriptionShippingConfig(id, adminPaysShipping, shippingCost, includeInTotal, shippingProvider, shippingServiceId, trackingCode, labelUrl, estimatedDeliveryDays);
            }
        }
    }
}
