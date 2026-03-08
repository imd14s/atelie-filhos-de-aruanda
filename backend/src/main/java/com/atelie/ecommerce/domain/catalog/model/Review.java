package com.atelie.ecommerce.domain.catalog.model;

import lombok.Builder;
import lombok.Getter;
import java.time.LocalDateTime;
import java.util.List;

@Getter
@Builder
public class Review {
    private String id;
    private String productId;
    private String userId;
    private String orderId;
    private String userName;
    private int rating;
    private String comment;
    private List<String> mediaUrls;
    private LocalDateTime createdAt;
    private boolean approved;
    private String reply;
    private String userPhotoUrl;
}
