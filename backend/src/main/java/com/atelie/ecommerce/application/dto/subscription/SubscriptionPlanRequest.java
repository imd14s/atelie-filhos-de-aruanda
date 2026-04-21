package com.atelie.ecommerce.application.dto.subscription;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;



@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SubscriptionPlanRequest {
    private String name;
    private String type;
    private String description;
    private String detailedDescription;
    private BigDecimal basePrice;
    private Integer minProducts;
    private Integer maxProducts;
    private Boolean isCouponPack;
    private Integer couponBundleCount;
    private BigDecimal couponDiscountPercentage;
    private Integer couponValidityDays;
    private Boolean active;
    private List<FrequencyRuleRequest> frequencyRules;
    private List<ProductRequest> products;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class FrequencyRuleRequest {
        private String frequency;
        private BigDecimal discountPercentage;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ProductRequest {
        private UUID productId;
        private Integer quantity;
    }
}
