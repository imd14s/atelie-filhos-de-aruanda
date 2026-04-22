package com.atelie.ecommerce.domain.catalog.model;


import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import lombok.Builder;
import lombok.Getter;
@Getter
@Builder
public class Review {
    private final UUID reviewId;
    private final UUID productId;
    private final UUID userId;
    private final UUID orderId;
    private final String userName;
    private final String userPhotoUrl;
    private final int rating;
    private final String comment;
    private final List<String> mediaUrls;
    private final LocalDateTime createdAt;
    private final boolean approved;
    private final String reply;

    public Review approve() {
        return Review.builder()
                .reviewId(this.reviewId)
                .productId(this.productId)
                .userId(this.userId)
                .orderId(this.orderId)
                .userName(this.userName)
                .userPhotoUrl(this.userPhotoUrl)
                .rating(this.rating)
                .comment(this.comment)
                .mediaUrls(this.mediaUrls)
                .createdAt(this.createdAt)
                .approved(true)
                .reply(this.reply)
                .build();
    }

    public Review withReply(String reply) {
        return Review.builder()
                .reviewId(this.reviewId)
                .productId(this.productId)
                .userId(this.userId)
                .orderId(this.orderId)
                .userName(this.userName)
                .userPhotoUrl(this.userPhotoUrl)
                .rating(this.rating)
                .comment(this.comment)
                .mediaUrls(this.mediaUrls)
                .createdAt(this.createdAt)
                .approved(this.approved)
                .reply(reply)
                .build();
    }
}
