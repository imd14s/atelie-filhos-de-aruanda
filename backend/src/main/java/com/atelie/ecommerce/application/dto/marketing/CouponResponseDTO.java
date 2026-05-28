package com.atelie.ecommerce.application.dto.marketing;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

public record CouponResponseDTO(UUID id, String code, String description, String discountType, BigDecimal discountValue,
		BigDecimal minPurchaseAmount, LocalDateTime validFrom, LocalDateTime expiresAt, boolean active,
		Integer usageLimit, Integer usageCount, Integer usageLimitPerUser, Boolean isPublic,
		Boolean requiresSubscription) {

    public UUID getId() { return id; }
    public String getCode() { return code; }
    public String getDescription() { return description; }
    public String getType() { return discountType; } // Test expected 'getType'
    public BigDecimal getValue() { return discountValue; } // Test expected 'getValue'
    public BigDecimal getMinPurchaseValue() { return minPurchaseAmount; } // Test expected 'getMinPurchaseValue'
    public LocalDateTime getStartDate() { return validFrom; } // Test expected 'getStartDate'
    public LocalDateTime getEndDate() { return expiresAt; } // Test expected 'getEndDate'
    public boolean getActive() { return active; } // Test expected 'getActive'
    public Integer getUsageLimit() { return usageLimit; }
    public Integer getUsedCount() { return usageCount; } // Test expected 'getUsedCount'
    public Integer getUsageLimitPerUser() { return usageLimitPerUser; }
    public Boolean getIsPublic() { return isPublic; }
    public Boolean getRequiresSubscription() { return requiresSubscription; }
}
