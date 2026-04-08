package com.atelie.ecommerce.application.dto.subscription;

import lombok.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SubscriptionPriceCalculateRequest {

    private UUID planId;

    private String frequency;

    private List<ProductSelection> selectedProducts;

    private String cep;

    private BigDecimal shippingCost;

    private Boolean includeShippingInTotal;

    private Boolean adminPaysShipping;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ProductSelection {
        private UUID productId;
        private Integer quantity;
    }
}