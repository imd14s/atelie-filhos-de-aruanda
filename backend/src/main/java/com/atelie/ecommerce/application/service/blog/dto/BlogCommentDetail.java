package com.atelie.ecommerce.application.service.blog.dto;


import com.atelie.ecommerce.domain.blog.model.BlogComment;
import lombok.Builder;
@Builder
public record BlogCommentDetail(
    BlogComment comment,
    String userName,
    String userPhotoUrl,
    String postTitle
) {}
