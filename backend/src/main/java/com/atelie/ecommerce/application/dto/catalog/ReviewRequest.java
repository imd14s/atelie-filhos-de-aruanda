package com.atelie.ecommerce.application.dto.catalog;

import java.util.List;
import lombok.Data;



@Data
public class ReviewRequest {
    private String productId;
    private String userId;
    private String userName;
    private int rating;
    private String comment;
    private List<String> mediaUrls;
}
