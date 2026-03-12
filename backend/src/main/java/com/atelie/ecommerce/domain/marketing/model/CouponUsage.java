package com.atelie.ecommerce.domain.marketing.model;

import lombok.*;
import java.time.LocalDateTime;
import java.util.UUID;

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
