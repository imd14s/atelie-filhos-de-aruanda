package com.atelie.ecommerce.domain.marketing.model;

import java.time.LocalDateTime;
import java.util.UUID;

import lombok.*;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CouponUsage {
    private UUID id;
    private Coupon coupon;
    private UUID userId;
    private UUID orderId;
    private LocalDateTime usedAt;
}
