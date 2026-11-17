package com.atelie.ecommerce.application.dto.marketing;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import lombok.Getter;
import lombok.Setter;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import com.atelie.ecommerce.domain.marketing.model.Coupon;

/**
 * DTO para criação e atualização de cupons. Erradica a exposição direta da
 * entidade de domínio nos endpoints de marketing.
 */
@Getter
@Setter
public class CouponRequestDTO {

	@NotBlank(message = "O código do cupom é obrigatório")
	private String code;

	@NotNull(message = "O tipo do cupom é obrigatório")
	private Coupon.CouponType type;

	@NotNull(message = "O valor do cupom é obrigatório")
	@DecimalMin(value = "0.01", message = "O valor do cupom deve ser maior que zero")
	private BigDecimal value;

	private BigDecimal minPurchaseValue;

	/**
	 * Limite total de usos do cupom. {@code null} significa que o cupom nao tem
	 * limite total de usos (ilimitado).
	 */
	@Min(value = 1, message = "O limite total deve ser maior que zero")
	private Integer maxUsage;

	private Integer usageLimitPerUser;

	private LocalDateTime expiresAt;

	private Boolean active;

	private Boolean isPublic;

	private Boolean requiresSubscription;

	private List<UUID> validProductIds;

    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }
    public Coupon.CouponType getType() { return type; }
    public void setType(Coupon.CouponType type) { this.type = type; }
    public BigDecimal getValue() { return value; }
    public void setValue(BigDecimal value) { this.value = value; }
    public BigDecimal getMinPurchaseValue() { return minPurchaseValue; }
    public void setMinPurchaseValue(BigDecimal minPurchaseValue) { this.minPurchaseValue = minPurchaseValue; }
    public Integer getMaxUsage() { return maxUsage; }
    public void setMaxUsage(Integer maxUsage) { this.maxUsage = maxUsage; }
    public Integer getUsageLimitPerUser() { return usageLimitPerUser; }
    public void setUsageLimitPerUser(Integer usageLimitPerUser) { this.usageLimitPerUser = usageLimitPerUser; }
    public LocalDateTime getExpiresAt() { return expiresAt; }
    public void setExpiresAt(LocalDateTime expiresAt) { this.expiresAt = expiresAt; }
    public Boolean isActive() { return active; }
    public void setActive(Boolean active) { this.active = active; }
    public Boolean getIsPublic() { return isPublic; }
    public void setIsPublic(Boolean isPublic) { this.isPublic = isPublic; }
    public Boolean getRequiresSubscription() { return requiresSubscription; }
    public void setRequiresSubscription(Boolean requiresSubscription) { this.requiresSubscription = requiresSubscription; }
    public List<UUID> getValidProductIds() { return validProductIds; }
    public void setValidProductIds(List<UUID> validProductIds) { this.validProductIds = validProductIds; }

    public static Builder builder() {
	return new Builder();
    }

    public static class Builder {
	private CouponRequestDTO request = new CouponRequestDTO();

	public Builder code(String code) { request.setCode(code); return this; }
	public Builder type(Coupon.CouponType type) { request.setType(type); return this; }
	public Builder value(BigDecimal value) { request.setValue(value); return this; }
	public Builder minPurchaseValue(BigDecimal minPurchaseValue) { request.setMinPurchaseValue(minPurchaseValue); return this; }
	public Builder maxUsage(Integer maxUsage) { request.setMaxUsage(maxUsage); return this; }
	public Builder usageLimitPerUser(Integer usageLimitPerUser) { request.setUsageLimitPerUser(usageLimitPerUser); return this; }
	public Builder expiresAt(LocalDateTime expiresAt) { request.setExpiresAt(expiresAt); return this; }
	public Builder active(boolean active) { request.setActive(active); return this; }
	public Builder isPublic(Boolean isPublic) { request.setIsPublic(isPublic); return this; }
	public Builder requiresSubscription(Boolean requiresSubscription) { request.setRequiresSubscription(requiresSubscription); return this; }
	public Builder validProductIds(List<UUID> validProductIds) { request.setValidProductIds(validProductIds); return this; }

	public CouponRequestDTO build() {
	    return request;
	}
    }
}
