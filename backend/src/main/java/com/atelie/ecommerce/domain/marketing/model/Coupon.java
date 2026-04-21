package com.atelie.ecommerce.domain.marketing.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import lombok.*;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Coupon {

    private UUID id;
    private String code;
    private CouponType type;
    private BigDecimal value;
    private LocalDateTime startDate;
    private LocalDateTime endDate;
    private Integer usageLimit;
    private Integer usageLimitPerUser;
    private BigDecimal minPurchaseValue;
    private UUID ownerId;
    private Integer usedCount;
    private Boolean active;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    @Builder.Default
    private List<UUID> validProductIds = new ArrayList<>();
    private Boolean isPublic;
    private Boolean requiresSubscription;

    public enum CouponType {
        PERCENTAGE, FIXED
    }
}
