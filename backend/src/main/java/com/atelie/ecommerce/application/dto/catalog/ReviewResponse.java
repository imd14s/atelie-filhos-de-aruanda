package com.atelie.ecommerce.application.dto.catalog;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class ReviewResponse {
 	private UUID reviewId;
 	private UUID productId;
 	private UUID orderId;
 	private UUID userId;
 	private String userName;
 	private String productName;
 	private String productSlug;
 	private String productImage;
 	private int rating;
 	private String comment;
 	private List<String> mediaUrls;
 	private LocalDateTime createdAt;
 	private boolean approved;
 	private String reply;
 	private String userPhotoUrl;

 public UUID getId() {
  return reviewId;
 }
}
