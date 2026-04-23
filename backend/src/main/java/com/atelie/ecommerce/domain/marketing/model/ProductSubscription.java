package com.atelie.ecommerce.domain.marketing.model;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class ProductSubscription {
 private UUID subscriptionId;
 	private UUID userId;
 	private UUID productId;
 	private Integer frequencyDays;
 	private LocalDate nextDelivery;
 	private String status;
 	private BigDecimal price;
 	private LocalDateTime createdAt;
 	private LocalDateTime updatedAt;

 public UUID getId() {
  return subscriptionId;
 }
}
