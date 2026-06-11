package com.atelie.ecommerce.application.service.blog.dto;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import lombok.Builder;

import com.atelie.ecommerce.domain.blog.model.BlogPost;

@Builder
public record BlogPostDetail(BlogPost post, List<BlogPostProductDetail> products) {
	@Builder
	public record BlogPostProductDetail(UUID productId, UUID parentProductId, int position, String title, String slug, BigDecimal price, String imageUrl) {
	}
}
