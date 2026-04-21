package com.atelie.ecommerce.application.dto.marketing;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import com.atelie.ecommerce.domain.marketing.model.Coupon;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;




/**
 * DTO para criação e atualização de cupons.
 * Erradica a exposição direta da entidade de domínio nos endpoints de marketing.
 */
@Getter
@Setter
public class CouponRequestDTO {
    
    @NotBlank(message = "O código do cupom é obrigatório")
    private String code;
    
    @NotNull(message = "O tipo do cupom é obrigatório")
    private Coupon.CouponType type;
    
    @NotNull(message = "O valor do cupom é obrigatório")
    private BigDecimal value;
    
    private BigDecimal minPurchaseValue;
    
    private Integer maxUsage;
    
    private Integer usageLimitPerUser;
    
    private LocalDateTime expiresAt;
    
    private boolean active = true;
    
    private Boolean isPublic;
    
    private Boolean requiresSubscription;
    
    private List<UUID> validProductIds;
}
