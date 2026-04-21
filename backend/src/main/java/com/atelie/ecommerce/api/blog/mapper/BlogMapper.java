package com.atelie.ecommerce.api.blog.mapper;

import java.util.List;
import java.util.stream.Collectors;

import com.atelie.ecommerce.application.dto.blog.*;
import com.atelie.ecommerce.domain.blog.model.*;
import org.springframework.stereotype.Component;





@Component
public class BlogMapper {

    public BlogCategoryResponse toResponse(BlogCategory category) {
        if (category == null) return null;
        return BlogCategoryResponse.builder()
                .id(category.getId())
                .name(category.getName())
                .parentId(category.getParentId())
                .active(category.getActive())
                .createdAt(category.getCreatedAt())
                .updatedAt(category.getUpdatedAt())
                .build();
    }

    public List<BlogCategoryResponse> toCategoryResponseList(List<BlogCategory> categories) {
        return categories.stream().map(this::toResponse).collect(Collectors.toList());
    }

    public BlogPostResponse toResponse(BlogPost post, List<BlogPostProductDto> products) {
        if (post == null) return null;
        return BlogPostResponse.builder()
                .id(post.getId())
                .title(post.getTitle())
                .slug(post.getSlug())
                .content(post.getContent())
                .coverImageUrl(post.getCoverImageUrl())
                .videoUrl(post.getVideoUrl())
                .categoryId(post.getCategoryId())
                .productId(post.getProductId())
                .active(post.getActive())
                .createdAt(post.getCreatedAt())
                .updatedAt(post.getUpdatedAt())
                .products(products)
                .build();
    }

    public BlogCommentResponse toResponse(BlogComment comment, String userName, String userPhotoUrl, String postTitle) {
        if (comment == null) return null;
        return BlogCommentResponse.builder()
                .id(comment.getId())
                .postId(comment.getPostId())
                .postTitle(postTitle)
                .userId(comment.getUserId())
                .userName(userName)
                .userPhotoUrl(userPhotoUrl)
                .content(comment.getContent())
                .status(comment.getStatus())
                .createdAt(comment.getCreatedAt())
                .reply(comment.getReply())
                .repliedAt(comment.getRepliedAt())
                .build();
    }
}
