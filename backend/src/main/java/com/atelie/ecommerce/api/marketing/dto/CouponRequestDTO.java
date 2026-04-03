package com.atelie.ecommerce.api.marketing.dto;

import com.atelie.ecommerce.domain.marketing.model.Coupon;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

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
    
    private LocalDateTime expiresAt;
    
    private boolean active = true;
}
