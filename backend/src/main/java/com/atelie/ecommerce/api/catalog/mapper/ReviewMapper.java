package com.atelie.ecommerce.api.catalog.mapper;
import com.atelie.ecommerce.application.dto.catalog.ReviewResponse;
import com.atelie.ecommerce.domain.catalog.model.Review;
import org.springframework.stereotype.Component;





@Component
public class ReviewMapper {

    public ReviewResponse toResponse(Review review, String productName, String productImage) {
        if (review == null) return null;
        return ReviewResponse.builder()
                .id(review.getId())
                .productId(review.getProductId())
                .orderId(review.getOrderId())
                .userId(review.getUserId())
                .userName(review.getUserName())
                .productName(productName)
                .productImage(productImage)
                .rating(review.getRating())
                .comment(review.getComment())
                .mediaUrls(review.getMediaUrls())
                .createdAt(review.getCreatedAt())
                .approved(review.isApproved())
                .reply(review.getReply())
                .userPhotoUrl(review.getUserPhotoUrl())
                .build();
    }
}
