package com.atelie.ecommerce.infrastructure.persistence.order;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.UUID;

@Entity
@Table(name = "orders", indexes = {
    @Index(name = "idx_orders_user", columnList = "user_id"),
    @Index(name = "idx_orders_status", columnList = "status"),
    @Index(name = "idx_orders_external", columnList = "external_id"),
    @Index(name = "idx_orders_created", columnList = "created_at")
})
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class OrderEntity {

    @Id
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

    @Column(name = "external_id")
    private String externalId;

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
    private String paymentExternalId;

    @Column(name = "refund_id")
    private String refundId;

    @Column(name = "reverse_tracking_code")
    private String reverseTrackingCode;

    @Column(name = "customer_document")
    private String customerDocument;

    private Integer installments;

    @Column(name = "coupon_code")
    private String couponCode;



    // Getters e Setters Completos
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

    public com.atelie.ecommerce.infrastructure.persistence.auth.entity.UserEntity getUser() {
        return user;
    }

    public void setUser(com.atelie.ecommerce.infrastructure.persistence.auth.entity.UserEntity user) {
        this.user = user;
    }

    public com.atelie.ecommerce.domain.order.model.OrderStatus getStatus() {
        return status;
    }

    public void setStatus(com.atelie.ecommerce.domain.order.model.OrderStatus status) {
        this.status = status;
    }

    public BigDecimal getTotalAmount() { return totalAmount; }
    public void setTotalAmount(BigDecimal totalAmount) { this.totalAmount = totalAmount; }

    public String getPaymentMethod() { return paymentMethod; }
    public void setPaymentMethod(String paymentMethod) { this.paymentMethod = paymentMethod; }

    public BigDecimal getDiscount() { return discount; }
    public void setDiscount(BigDecimal discount) { this.discount = discount; }

    public String getSource() { return source; }
    public void setSource(String source) { this.source = source; }

    public String getExternalId() {
        return externalId;
    }

    public void setExternalId(String externalId) {
        this.externalId = externalId;
    }

    public String getUtmSource() { return utmSource; }
    public void setUtmSource(String utmSource) { this.utmSource = utmSource; }

    public String getUtmMedium() { return utmMedium; }
    public void setUtmMedium(String utmMedium) { this.utmMedium = utmMedium; }

    public String getUtmCampaign() { return utmCampaign; }
    public void setUtmCampaign(String utmCampaign) { this.utmCampaign = utmCampaign; }

    public Set<OrderItemEntity> getItems() {
        return items;
    }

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

    @PrePersist
    protected void onCreate() {
        ZoneId zone = ZoneId.of("America/Sao_Paulo");
        if (createdAt == null)
            createdAt = OffsetDateTime.now(zone);
        updatedAt = OffsetDateTime.now(zone);
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = OffsetDateTime.now(ZoneId.of("America/Sao_Paulo"));
    }
}
