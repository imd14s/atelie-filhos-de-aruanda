package com.atelie.ecommerce.application.service.blog.dto;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import com.atelie.ecommerce.domain.blog.model.BlogPost;
import lombok.Builder;

@Builder
public record BlogPostDetail(
    BlogPost post,
    List<BlogPostProductDetail> products
) {
    @Builder
    public record BlogPostProductDetail(
        UUID productId,
        int position,
        String name,
        BigDecimal price,
        String imageUrl
    ) {}
}
