package com.atelie.ecommerce.api.catalog.dto;

import lombok.Builder;
import lombok.Data;
import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
public class ReviewResponse {
    private String id;
    private String productId;
    private String orderId;
    private String userId;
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
