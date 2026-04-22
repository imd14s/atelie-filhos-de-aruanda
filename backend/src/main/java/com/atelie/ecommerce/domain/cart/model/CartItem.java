package com.atelie.ecommerce.domain.cart.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CartItem {
	private UUID id;
	private UUID cartId;
	private UUID productId;
	private UUID variantId;
	private String productName;
	private BigDecimal price;
	private String imageUrl;
	private Integer quantity;
	private LocalDateTime addedAt;
}
