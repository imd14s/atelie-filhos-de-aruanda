package com.atelie.ecommerce.application.service.blog.dto;

import com.atelie.ecommerce.domain.blog.model.BlogPost;
import lombok.Builder;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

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
