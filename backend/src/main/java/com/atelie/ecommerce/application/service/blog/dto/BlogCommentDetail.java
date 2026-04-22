package com.atelie.ecommerce.application.service.blog.dto;

import lombok.Builder;

import com.atelie.ecommerce.domain.blog.model.BlogComment;

@Builder
public record BlogCommentDetail(BlogComment comment, String userName, String userPhotoUrl, String postTitle) {
}
