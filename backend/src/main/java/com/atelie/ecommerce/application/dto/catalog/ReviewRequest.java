package com.atelie.ecommerce.application.dto.catalog;

import lombok.Data;
import java.util.List;

@Data
public class ReviewRequest {
    private String productId;
    private String userId;
    private String userName;
    private int rating;
    private String comment;
    private List<String> mediaUrls;
}
