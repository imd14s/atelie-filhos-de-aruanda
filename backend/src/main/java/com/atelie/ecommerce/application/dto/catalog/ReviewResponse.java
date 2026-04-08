package com.atelie.ecommerce.application.dto.catalog;

import lombok.Builder;
import lombok.Data;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Data
@Builder
public class ReviewResponse {
    private UUID id;
    private UUID productId;
    private UUID orderId;
    private UUID userId;
    private String userName;
    private String productName;
    private String productImage;
    private int rating;
    private String comment;
    private List<String> mediaUrls;
    private LocalDateTime createdAt;
    private boolean approved;
    private String reply;
    private String userPhotoUrl;
}
