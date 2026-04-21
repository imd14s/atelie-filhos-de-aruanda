package com.atelie.ecommerce.application.dto.subscription;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import lombok.*;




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