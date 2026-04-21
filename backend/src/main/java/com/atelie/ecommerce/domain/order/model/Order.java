package com.atelie.ecommerce.domain.order.model;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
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
    private String externalId;
    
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
    private String trackingCode;
    private String shippingIdExternal;
    private String reverseTrackingCode;
    private String customerDocument;
    private Integer installments;
    
    // Devoluções e Cancelamento
    private String cancelReason;
    private String refundId;
    private String paymentIdExternal;

    /**
     * Calcula o valor final real do pedido: Subtotal + Frete - Desconto.
     */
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
}
