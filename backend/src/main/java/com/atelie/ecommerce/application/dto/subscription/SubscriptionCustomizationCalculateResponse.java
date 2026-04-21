package com.atelie.ecommerce.application.dto.subscription;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import lombok.*;




@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SubscriptionCustomizationCalculateResponse {

    private UUID templateId;
    private UUID planId;
    private String planName;
    private String planImageUrl;
    private Integer minProducts;
    private Integer maxProducts;
    private List<String> availableFrequencies;
    
    private List<UUID> selectedProductIds;
    private String frequency;
    private Integer quantity;
    
    private BigDecimal basePrice;
    private BigDecimal productsPrice;
    private BigDecimal discountPercentage;
    private BigDecimal discountAmount;
    private BigDecimal shippingCost;
    private BigDecimal finalPrice;
    
    private Boolean isValid;
    private String validationMessage;
}
