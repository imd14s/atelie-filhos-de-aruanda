package com.atelie.ecommerce.application.dto.subscription;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import lombok.*;

import com.fasterxml.jackson.annotation.JsonProperty;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SubscriptionCustomizationResponse {

@JsonProperty("id")
private UUID identifier;
	private UUID userId;
	private UUID templateId;
	private UUID planId;
	private List<UUID> selectedProductIds;
	private String frequency;
	private Integer quantity;
	private BigDecimal calculatedTotal;
	private BigDecimal basePrice;
	private BigDecimal discountAmount;
	private BigDecimal shippingCost;
	private String status;
	private String notes;
	private LocalDateTime createdAt;
	private LocalDateTime updatedAt;

	private String planName;
	private String planImageUrl;
	private Integer minProducts;
	private Integer maxProducts;
	private List<String> availableFrequencies;
}
