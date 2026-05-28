package com.atelie.ecommerce.domain.payment.model;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

/**
 * Modelo de domínio para requisição de pagamento. Garante tipagem forte e
 * soberania do domínio sobre detalhes do gateway.
 */
public class PaymentRequest {
	private final UUID orderId;
	private final String customerName;
	private final String customerEmail;
	private final String customerDocument;
	private final String customerPhone;
	private final BigDecimal amount;
	private final String paymentMethod;
	private final String paymentMethodId;
	private final String token;
	private final String cardId;
	private final Integer installments;
	private final String issuerId;
	private final String deviceId;
	private final String customerId; // Payer ID no gateway
	private final String addressStreet;
	private final String addressNumber;
	private final String addressComplement;
	private final String addressDistrict;
	private final String addressCity;
	private final String addressZipCode;
	private final String addressState;
	private final String addressCountry;
    private final List<PaymentItem> items;
    private final String securityCode;
    private final String attemptId;

    public UUID getOrderId() { return orderId; }
    public String getCustomerName() { return customerName; }
    public String getCustomerEmail() { return customerEmail; }
    public String getCustomerDocument() { return customerDocument; }
    public String getCustomerPhone() { return customerPhone; }
    public BigDecimal getAmount() { return amount; }
    public String getPaymentMethod() { return paymentMethod; }
    public String getPaymentMethodId() { return paymentMethodId; }
    public String getToken() { return token; }
    public String getCardId() { return cardId; }
    public Integer getInstallments() { return installments; }
    public String getIssuerId() { return issuerId; }
    public String getDeviceId() { return deviceId; }
    public String getCustomerId() { return customerId; }
    public String getAddressStreet() { return addressStreet; }
    public String getAddressNumber() { return addressNumber; }
    public String getAddressComplement() { return addressComplement; }
    public String getAddressDistrict() { return addressDistrict; }
    public String getAddressCity() { return addressCity; }
    public String getAddressZipCode() { return addressZipCode; }
    public String getAddressState() { return addressState; }
    public String getAddressCountry() { return addressCountry; }
    public List<PaymentItem> getItems() { return items; }
    public String getSecurityCode() { return securityCode; }
    public String getAttemptId() { return attemptId; }

    public PaymentRequest(UUID orderId, String customerName, String customerEmail, String customerDocument, String customerPhone, BigDecimal amount, String paymentMethod, String paymentMethodId, String token, String cardId, Integer installments, String issuerId, String deviceId, String customerId, String addressStreet, String addressNumber, String addressComplement, String addressDistrict, String addressCity, String addressZipCode, String addressState, String addressCountry, List<PaymentItem> items, String securityCode, String attemptId) {
        this.orderId = orderId; this.customerName = customerName; this.customerEmail = customerEmail; this.customerDocument = customerDocument; this.customerPhone = customerPhone; this.amount = amount; this.paymentMethod = paymentMethod; this.paymentMethodId = paymentMethodId; this.token = token; this.cardId = cardId; this.installments = installments; this.issuerId = issuerId; this.deviceId = deviceId; this.customerId = customerId; this.addressStreet = addressStreet; this.addressNumber = addressNumber; this.addressComplement = addressComplement; this.addressDistrict = addressDistrict; this.addressCity = addressCity; this.addressZipCode = addressZipCode; this.addressState = addressState; this.addressCountry = addressCountry; this.items = items; this.securityCode = securityCode; this.attemptId = attemptId;
    }

    public static PaymentRequestBuilder builder() { return new PaymentRequestBuilder(); }

    public static class PaymentRequestBuilder {
        private UUID orderId; private String customerName; private String customerEmail; private String customerDocument; private String customerPhone; private BigDecimal amount; private String paymentMethod; private String paymentMethodId; private String token; private String cardId; private Integer installments; private String issuerId; private String deviceId; private String customerId; private String addressStreet; private String addressNumber; private String addressComplement; private String addressDistrict; private String addressCity; private String addressZipCode; private String addressState; private String addressCountry; private List<PaymentItem> items; private String securityCode; private String attemptId;

        public PaymentRequestBuilder orderId(UUID orderId) { this.orderId = orderId; return this; }
        public PaymentRequestBuilder customerName(String customerName) { this.customerName = customerName; return this; }
        public PaymentRequestBuilder customerEmail(String customerEmail) { this.customerEmail = customerEmail; return this; }
        public PaymentRequestBuilder customerDocument(String customerDocument) { this.customerDocument = customerDocument; return this; }
        public PaymentRequestBuilder customerPhone(String customerPhone) { this.customerPhone = customerPhone; return this; }
        public PaymentRequestBuilder amount(BigDecimal amount) { this.amount = amount; return this; }
        public PaymentRequestBuilder paymentMethod(String paymentMethod) { this.paymentMethod = paymentMethod; return this; }
        public PaymentRequestBuilder paymentMethodId(String paymentMethodId) { this.paymentMethodId = paymentMethodId; return this; }
        public PaymentRequestBuilder token(String token) { this.token = token; return this; }
        public PaymentRequestBuilder cardId(String cardId) { this.cardId = cardId; return this; }
        public PaymentRequestBuilder installments(Integer installments) { this.installments = installments; return this; }
        public PaymentRequestBuilder issuerId(String issuerId) { this.issuerId = issuerId; return this; }
        public PaymentRequestBuilder deviceId(String deviceId) { this.deviceId = deviceId; return this; }
        public PaymentRequestBuilder customerId(String customerId) { this.customerId = customerId; return this; }
        public PaymentRequestBuilder addressStreet(String addressStreet) { this.addressStreet = addressStreet; return this; }
        public PaymentRequestBuilder addressNumber(String addressNumber) { this.addressNumber = addressNumber; return this; }
        public PaymentRequestBuilder addressComplement(String addressComplement) { this.addressComplement = addressComplement; return this; }
        public PaymentRequestBuilder addressDistrict(String addressDistrict) { this.addressDistrict = addressDistrict; return this; }
        public PaymentRequestBuilder addressCity(String addressCity) { this.addressCity = addressCity; return this; }
        public PaymentRequestBuilder addressZipCode(String addressZipCode) { this.addressZipCode = addressZipCode; return this; }
        public PaymentRequestBuilder addressState(String addressState) { this.addressState = addressState; return this; }
        public PaymentRequestBuilder addressCountry(String addressCountry) { this.addressCountry = addressCountry; return this; }
        public PaymentRequestBuilder items(List<PaymentItem> items) { this.items = items; return this; }
        public PaymentRequestBuilder securityCode(String securityCode) { this.securityCode = securityCode; return this; }
        public PaymentRequestBuilder attemptId(String attemptId) { this.attemptId = attemptId; return this; }

        public PaymentRequest build() {
            if (attemptId == null) {
                attemptId = UUID.randomUUID().toString();
            }
            return new PaymentRequest(orderId, customerName, customerEmail, customerDocument, customerPhone, amount, paymentMethod, paymentMethodId, token, cardId, installments, issuerId, deviceId, customerId, addressStreet, addressNumber, addressComplement, addressDistrict, addressCity, addressZipCode, addressState, addressCountry, items, securityCode, attemptId);
        }
    }

    public PaymentRequestBuilder toBuilder() {
        return new PaymentRequestBuilder()
            .orderId(this.orderId)
            .customerName(this.customerName)
            .customerEmail(this.customerEmail)
            .customerDocument(this.customerDocument)
            .customerPhone(this.customerPhone)
            .amount(this.amount)
            .paymentMethod(this.paymentMethod)
            .paymentMethodId(this.paymentMethodId)
            .token(this.token)
            .cardId(this.cardId)
            .installments(this.installments)
            .issuerId(this.issuerId)
            .deviceId(this.deviceId)
            .customerId(this.customerId)
            .addressStreet(this.addressStreet)
            .addressNumber(this.addressNumber)
            .addressComplement(this.addressComplement)
            .addressDistrict(this.addressDistrict)
            .addressCity(this.addressCity)
            .addressZipCode(this.addressZipCode)
            .addressState(this.addressState)
            .addressCountry(this.addressCountry)
            .items(this.items)
            .securityCode(this.securityCode)
            .attemptId(this.attemptId);
    }

	public static class PaymentItem {
		private final String id;
		private final String name;
		private final String description;
		private final String categoryId;
		private final Integer quantity;
		private final BigDecimal unitPrice;

        public String getId() { return id; }
        public String getName() { return name; }
        public String getTitle() { return getName(); }
        public String getProductTitle() { return getName(); }
        public String getDescription() { return description; }
        public String getCategoryId() { return categoryId; }
        public Integer getQuantity() { return quantity; }
        public BigDecimal getUnitPrice() { return unitPrice; }

        public PaymentItem(String id, String name, String description, String categoryId, Integer quantity, BigDecimal unitPrice) {
            this.id = id; this.name = name; this.description = description; this.categoryId = categoryId; this.quantity = quantity; this.unitPrice = unitPrice;
        }

        public static PaymentItemBuilder builder() { return new PaymentItemBuilder(); }

        public static class PaymentItemBuilder {
            private String id; private String name; private String description; private String categoryId; private Integer quantity; private BigDecimal unitPrice;

            public PaymentItemBuilder id(String id) { this.id = id; return this; }
            public PaymentItemBuilder title(String title) { this.name = title; return this; }
            public PaymentItemBuilder name(String name) { this.name = name; return this; }
            public PaymentItemBuilder description(String description) { this.description = description; return this; }
            public PaymentItemBuilder categoryId(String categoryId) { this.categoryId = categoryId; return this; }
            public PaymentItemBuilder quantity(Integer quantity) { this.quantity = quantity; return this; }
            public PaymentItemBuilder unitPrice(BigDecimal unitPrice) { this.unitPrice = unitPrice; return this; }

            public PaymentItem build() {
                return new PaymentItem(id, name, description, categoryId, quantity, unitPrice);
            }
        }
	}
}
