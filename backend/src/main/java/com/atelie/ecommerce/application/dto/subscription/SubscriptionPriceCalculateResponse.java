package com.atelie.ecommerce.application.dto.subscription;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;
import lombok.*;




@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SubscriptionPriceCalculateResponse {

    private UUID planId;
    private String planName;
    private String frequency;

    private BigDecimal basePrice;
    private BigDecimal productsPrice;
    private BigDecimal subtotal;
    private BigDecimal frequencyDiscountPercentage;
    private BigDecimal frequencyDiscountAmount;
    private BigDecimal subtotalWithDiscount;

    private Boolean adminPaysShipping;
    private BigDecimal shippingCost;
    private Boolean includeShippingInTotal;

    private BigDecimal finalPrice;

    private Boolean isValid;
    private String validationMessage;

    private LocalDateTime calculatedAt;
}