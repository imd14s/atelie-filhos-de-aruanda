package com.atelie.ecommerce.domain.order.model;

import java.math.BigDecimal;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OrderItem {
 private String orderItemId;
 private String productIdentifier;
 private String productVariantId;
 private String productName;
 private String productImageUrl;
 private String skuCode;
	private Integer quantity;
	private BigDecimal price;
	private BigDecimal discount;
}
