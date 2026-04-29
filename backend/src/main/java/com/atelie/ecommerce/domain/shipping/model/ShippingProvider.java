package com.atelie.ecommerce.domain.shipping.model;

import java.time.LocalDateTime;
import java.util.UUID;

import lombok.*;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ShippingProvider {
 private UUID providerId;
	private String title;
	private boolean enabled;
	private ShippingConfig config;
	private ShippingRuleSet rules;
	private ShippingHeaders headers;
	private LocalDateTime createdAt;
	private LocalDateTime updatedAt;
}
